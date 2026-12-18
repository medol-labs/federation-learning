package tech.medo.infrastructure.secondary.trainingorchestration.participantexecutionplan.generateparticipantexecutionplan

import com.fasterxml.jackson.databind.ObjectMapper
import java.security.MessageDigest
import java.util.HexFormat
import java.util.UUID
import org.springframework.stereotype.Component
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.RestClient
import tech.medo.domain.trainingorchestration.generateparticipantexecutionplan.InitialWeights
import tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.completehomomorphicaggregationsession.AggregatedModelFileUploadClient
import tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.completehomomorphicaggregationsession.AggregationRuntimeProperties
import tech.medo.infrastructure.secondary.trainingorchestration.traininground.submitglobalmodelevaluation.GlobalModelEvaluationRuntime
import tech.medo.trainingorchestration.generateparticipantexecutionplan.GenerateParticipantExecutionPlanCommand
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelProjection

@Component
class RuntimeEngineInitialWeights(
    builder: RestClient.Builder,
    private val mapper: ObjectMapper,
    private val runtime: GlobalModelEvaluationRuntime,
    private val storage: AggregatedModelFileUploadClient,
    private val properties: AggregationRuntimeProperties,
) : InitialWeights, tech.medo.domain.trainingorchestration.submittrainingjob.TrainingPreflight {
    private val client = builder.build()
    private val locks = Array(64) { Any() }

    override fun verify(configurationId: UUID, schemaId: UUID, jobId: UUID) {
        runtime.preflight(configurationId, schemaId, jobId) { config, endpoint ->
            val request = mutableMapOf<String, Any?>(
                "role" to "initialization",
                "modelPlugin" to requireNotNull(config.initialModelPlugin),
                "modelFormat" to requireNotNull(config.initialModelFormat),
                "initialSeed" to (requireNotNull(config.initialModelId).hashCode() and Int.MAX_VALUE),
                "featureSchemaId" to schemaId,
                "trainingRunConfigurationId" to configurationId,
                "modelInputConfig" to config.modelInputConfig?.takeIf(String::isNotBlank)?.let { mapper.readTree(it) },
                "evaluationConfig" to config.evaluationConfig?.takeIf(String::isNotBlank)?.let { mapper.readTree(it) },
            )
            val uri = requireNotNull(config.initialModelArtifactUri)
            if (!uri.startsWith("builtin://")) {
                request["modelContent"] = java.util.Base64.getEncoder().encodeToString(uploadedWeights(uri, config))
            }
            val result = checkEngine(endpoint, request)
            if ("modelContent" in request) {
                require(result.path("sha256").asText() == config.initialModelArtifactDigest?.removePrefix("sha256:")) {
                    "Initial weights verification failed"
                }
            }
            checkEngine(properties.requireRuntimeEngineEndpoint(), mapOf(
                "role" to "aggregation", "aggregationAlgorithm" to requireNotNull(config.aggregationAlgorithm)
            ))
        }
    }

    private fun checkEngine(endpoint: String, request: Map<String, Any?>): com.fasterxml.jackson.databind.JsonNode {
        val result = try {
            client.post().uri("$endpoint/training/preflight").body(request)
                .retrieve().body(com.fasterxml.jackson.databind.JsonNode::class.java)
        } catch (e: HttpClientErrorException) {
            val reason = runCatching { mapper.readTree(e.responseBodyAsString).path("error").asText() }
                .getOrNull()?.takeIf(String::isNotBlank)?.take(300) ?: e.statusCode.toString()
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "TRAINING_PREFLIGHT_FAILED",
                i18nKey = "errors.trainingorchestration.submitTrainingJob.preflightFailed",
                args = mapOf("reason" to reason),
                message = "Training preflight failed: $reason"
            )
        }
        require(result != null && result.path("ready").asBoolean()) { "Engine preflight failed" }
        return result
    }

    private fun fileId(uri: String) =
        UUID.fromString(uri.removePrefix("file://").substringAfterLast("/api/files/").removeSuffix("/content"))

    private fun uploadedWeights(uri: String, configuration: TrainingRunConfigurationCatalogReadModelProjection): ByteArray {
        val id = fileId(uri)
        val bytes = checkNotNull(client.get().uri("${properties.supportEndpoint.trimEnd('/')}/api/files/$id/content")
            .header("X-MEDOL-INTERNAL-TOKEN", properties.internalToken).retrieve().body(ByteArray::class.java))
        require(configuration.initialModelArtifactDigest?.removePrefix("sha256:") == sha256(bytes)) {
            "Initial model content differs from catalog digest. Re-register legacy uploads with a content digest."
        }
        return bytes
    }

    override fun prepare(
        command: GenerateParticipantExecutionPlanCommand,
        configuration: TrainingRunConfigurationCatalogReadModelProjection,
    ): InitialWeights.Artifact {
        val modelId = requireNotNull(configuration.initialModelId)
        val format = requireNotNull(configuration.initialModelFormat).uppercase()
        val plugin = requireNotNull(configuration.initialModelPlugin)
        val spec = configuration.modelInputConfig?.takeIf { it.isNotBlank() }?.let { mapper.readTree(it) }
        val uri = requireNotNull(configuration.initialModelArtifactUri)
        if (!uri.startsWith("builtin://")) {
            val bytes = uploadedWeights(uri, configuration)
            val digest = sha256(bytes)
            runtime.withInitializer(command.trainingRunConfigurationId, command.featureSchemaId, command.trainingJobId) { endpoint ->
                val result = client.post().uri("$endpoint/initial-models/validate").body(mapOf(
                    "modelPlugin" to plugin, "modelFormat" to format, "modelInputConfig" to spec,
                    "trainingRunConfigurationId" to command.trainingRunConfigurationId,
                    "modelContent" to java.util.Base64.getEncoder().encodeToString(bytes),
                )).retrieve().body(com.fasterxml.jackson.databind.JsonNode::class.java)
                check(result?.path("sha256")?.asText() == digest) { "Initial weights verification failed" }
            }
            return InitialWeights.Artifact("file://${fileId(uri)}", "sha256:$digest")
        }
        // A retry or another platform replica addresses the same immutable Support file.
        val key = "initial-v1:${command.trainingJobId}:${command.trainingRunConfigurationId}:$modelId:$plugin:$format:$spec"
        val fileId = UUID.nameUUIDFromBytes(key.toByteArray())
        return synchronized(locks[fileId.hashCode().and(63)]) {
            val digest = storedDigest(fileId) ?: create(command, fileId, mapOf(
                "modelPlugin" to plugin, "modelFormat" to format, "modelInputConfig" to spec,
                "initialSeed" to (modelId.hashCode() and Int.MAX_VALUE),
            ))
            InitialWeights.Artifact("file://$fileId", "sha256:$digest")
        }
    }

    private fun storedDigest(id: UUID): String? = try {
        client.get().uri("${properties.supportEndpoint.trimEnd('/')}/api/files/$id/content")
            .header("X-MEDOL-INTERNAL-TOKEN", properties.internalToken)
            .retrieve().body(ByteArray::class.java)?.let(::sha256)
    } catch (_: HttpClientErrorException.NotFound) {
        null
    }

    private fun create(command: GenerateParticipantExecutionPlanCommand, id: UUID, request: Map<String, Any?>): String {
        val bytes = runtime.withInitializer(command.trainingRunConfigurationId, command.featureSchemaId, command.trainingJobId) { endpoint ->
            checkNotNull(client.post().uri("$endpoint/initial-models").body(request).retrieve().body(ByteArray::class.java))
        }
        val digest = sha256(bytes)
        val json = request["modelFormat"] == "JSON"
        val uploaded = storage.upload(
            properties.supportEndpoint, properties.internalToken, id, if (json) "$id.json" else "$id.pt",
            if (json) "application/json" else "application/octet-stream", bytes,
        )
        check(uploaded.fileId == id && uploaded.digest.removePrefix("sha256:") == digest) {
            "Initial weights checksum mismatch for $id"
        }
        // Support exposes downloads only after its file catalog projection has caught up.
        repeat(30) {
            storedDigest(id)?.let { actual ->
                check(actual == digest) { "Downloaded initial weights differ from stored weights for $id" }
                return actual
            }
            Thread.sleep(200)
        }
        error("Initial weights $id are not yet available from Support")
    }

    private fun sha256(bytes: ByteArray): String {
        require(bytes.isNotEmpty()) { "Empty initial weights" }
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes))
    }
}
