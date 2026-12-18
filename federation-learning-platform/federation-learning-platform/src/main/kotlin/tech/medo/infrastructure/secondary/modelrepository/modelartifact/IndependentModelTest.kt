package tech.medo.infrastructure.secondary.modelrepository.modelartifact

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import java.time.Instant
import java.util.Base64
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import org.slf4j.LoggerFactory
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.web.client.RestClient
import tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.completehomomorphicaggregationsession.AggregationRuntimeProperties
import tech.medo.infrastructure.secondary.trainingorchestration.traininground.submitglobalmodelevaluation.GlobalModelEvaluationRuntime
import tech.medo.infrastructure.secondary.trainingorchestration.traininground.submitglobalmodelevaluation.evaluationResult
import tech.medo.modelrepository.modelartifactcatalog.ModelArtifactCatalogReadModelProjection
import tech.medo.modelrepository.modelartifactcatalog.ModelArtifactCatalogReadModelRepository

internal fun ModelArtifactCatalogReadModelProjection.attachTest(mapper: ObjectMapper, inbox: ArtifactMetadataInbox) {
    val summary = mapper.readTree(requireNotNull(evaluationSummary)) as ObjectNode
    val report = inbox.testReport?.let { mapper.readTree(it) } ?: mapper.createObjectNode()
        .put("status", inbox.testStatus ?: "QUEUED").put("attempts", inbox.testAttempts ?: 0)
    summary.set<JsonNode>("independentTest", report)
    evaluationSummary = summary.toString()
    projectionUpdatedAt = java.time.LocalDateTime.now(java.time.ZoneOffset.UTC)
}

@Component
class IndependentModelTest(
    private val inboxes: ArtifactMetadataInboxes,
    private val rows: ModelArtifactCatalogReadModelRepository,
    private val transactions: TransactionTemplate,
    private val mapper: ObjectMapper,
    private val engines: GlobalModelEvaluationRuntime,
    private val properties: AggregationRuntimeProperties,
    builder: RestClient.Builder,
) {
    private val client = builder.build()
    private val log = LoggerFactory.getLogger(javaClass)
    private val busy = AtomicBoolean()
    private val executor = Executors.newSingleThreadExecutor()

    @jakarta.annotation.PreDestroy
    fun close() { executor.shutdownNow() }

    @Scheduled(fixedDelay = 5000)
    fun poll() {
        if (!busy.compareAndSet(false, true)) return
        executor.execute {
            try {
                runNext()
            } catch (_: OptimisticLockingFailureException) {
                // Another replica claimed this model or its projection changed concurrently.
            } catch (ex: Exception) {
                log.error("Independent test worker failed", ex)
            } finally {
                busy.set(false)
            }
        }
    }

    internal fun runNext() {
        // Commit the versioned lease before starting a potentially long engine job.
        val claim = transactions.execute {
            val inbox = inboxes.findFirstByTestDueAtLessThanEqualOrderByTestDueAtAsc(Instant.now()) ?: return@execute null
            val attempt = (inbox.testAttempts ?: 0) + 1
            inbox.testAttempts = attempt
            inbox.testStatus = "RUNNING"
            inbox.testDueAt = Instant.now().plusSeconds(1200)
            inboxes.saveAndFlush(inbox)
            val row = checkNotNull(rows.findProjectionById(inbox.modelId))
            row.attachTest(mapper, inbox)
            rows.save(row)
            inbox.modelId to attempt
        } ?: return
        val (id, attempt) = claim
        val result = runCatching { evaluate(checkNotNull(rows.findProjectionById(id))) }
        result.exceptionOrNull()?.let { log.warn("Independent test failed: modelId={}, attempt={}", id, attempt, it) }
        transactions.executeWithoutResult {
            val inbox = inboxes.findById(id).orElseThrow()
            if (inbox.testAttempts != attempt || inbox.testReport != null) return@executeWithoutResult
            val row = checkNotNull(rows.findProjectionById(id))
            if (result.isFailure && attempt < 3) {
                inbox.testStatus = "RETRYING"
                inbox.testDueAt = Instant.now().plusSeconds(30L * attempt)
            } else {
                val report = result.getOrElse { mapper.createObjectNode().put("status", "FAILED").put("attempts", attempt) }
                inbox.testStatus = report.required("status").asText()
                inbox.testReport = report.toString()
                inbox.testDueAt = null
            }
            row.attachTest(mapper, inbox)
            rows.save(row)
            inboxes.save(inbox)
        }
    }

    internal fun evaluate(row: ModelArtifactCatalogReadModelProjection): ObjectNode {
        require(row.selectedForJob == true && row.modelScope == "GLOBAL")
        val id = requireNotNull(row.modelId)
        val config = requireNotNull(row.trainingRunConfigurationId)
        val schema = requireNotNull(row.featureSchemaId)
        val plan = mapper.readTree(requireNotNull(row.trainingSnapshot)).required("evaluationConfig")
        val validation = plan.required("validationDataset")
        val test = plan.required("testDataset")
        require(validation.required("sha256").asText() == row.validationDatasetDigest &&
            validation.required("version").asText() == row.validationDatasetVersion)
        val digest = requireNotNull(row.modelArtifactDigest).lowercase().removePrefix("sha256:")
        val bytes = checkNotNull(client.get().uri("${properties.supportEndpoint.trimEnd('/')}/api/files/$id/content")
            .header("X-MEDOL-INTERNAL-TOKEN", properties.internalToken).retrieve().body(ByteArray::class.java))
        val body = mapOf(
            "modelContent" to Base64.getEncoder().encodeToString(bytes), "modelArtifactDigest" to digest,
            "modelPlugin" to row.modelPlugin, "modelInputConfig" to row.modelInputConfig?.let { mapper.readTree(it) },
            "featureSchemaId" to schema, "trainingRunConfigurationId" to config,
            "selectedForJob" to true, "modelScope" to row.modelScope, "evaluationConfig" to plan,
        )
        val report = engines.withTestEndpoint(config, schema, id) { endpoint ->
            checkNotNull(client.post().uri("$endpoint/evaluations/test").body(body).retrieve().body(ObjectNode::class.java))
        }
        require(report.required("modelArtifactDigest").asText() == digest &&
            report.required("testDatasetDigest") == test.required("sha256") &&
            report.required("testDatasetVersion") == test.required("version"))
        val normalized = report.deepCopy()
        normalized.set<JsonNode>("validationDatasetDigest", report.required("testDatasetDigest"))
        normalized.set<JsonNode>("validationDatasetVersion", report.required("testDatasetVersion"))
        val checked = evaluationResult(normalized, row.evaluationTaskType)
        report.remove("statistics")
        return report.put("status", "SUCCEEDED").put("testDatasetId", test.required("id").asText())
            .put("globalAccuracy", checked.globalAccuracy)
    }
}
