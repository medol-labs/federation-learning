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
) : InitialWeights {
    private val client = builder.build()
    private val locks = Array(64) { Any() }

    override fun prepare(
        command: GenerateParticipantExecutionPlanCommand,
        configuration: TrainingRunConfigurationCatalogReadModelProjection,
    ): InitialWeights.Artifact {
        val modelId = requireNotNull(configuration.initialModelId)
        val format = requireNotNull(configuration.initialModelFormat).uppercase()
        val plugin = requireNotNull(configuration.initialModelPlugin)
        val spec = configuration.modelInputConfig?.takeIf { it.isNotBlank() }?.let { mapper.readTree(it) }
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
