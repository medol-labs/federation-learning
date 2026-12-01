package tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.completehomomorphicaggregationsession

import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.net.URI
import java.util.UUID

@Component
class EmbeddedAggregationService(
    private val artifactClient: AggregatedModelUpdateArtifactClient,
    private val fileUploadClient: AggregatedModelFileUploadClient,
    private val objectMapper: ObjectMapper,
    private val properties: AggregationRuntimeProperties
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun aggregate(
        aggregatedModelId: UUID,
        trainingJobId: UUID,
        roundNumber: Int,
        artifactRefs: List<String>,
        aggregationAlgorithm: String,
        secureAggregation: Boolean
    ): EmbeddedAggregationResult {
        require(artifactRefs.size == 1 && !secureAggregation) {
            "Embedded aggregation only supports one plaintext update. Configure runtime-engine aggregation."
        }
        val ref = artifactRefs.single()
        val update = artifactClient.download(properties.supportEndpoint, ref)
        val model = if (looksLikeJson(update)) {
            val document = objectMapper.readTree(update)
            if (document.path("format").asText() == "PYTORCH_STATE_DICT") {
                val weights = URI.create(document.path("weightArtifact").asText())
                val source = URI.create(ref)
                require(weights.scheme in setOf("http", "https") && weights.scheme == source.scheme &&
                    weights.rawAuthority == source.rawAuthority) { "Expected managed weights on the update file service." }
                AggregatedModelContent("PYTORCH_STATE_DICT", artifactClient.download(properties.supportEndpoint, weights.toString()))
            } else {
                require(document.has("weights") && document.has("bias")) { "Unsupported embedded update format." }
                AggregatedModelContent("JSON", update)
            }
        } else {
            // Older agents submitted the weight file directly for single-participant development.
            require(aggregationAlgorithm in legacyTorchAlgorithms) { "Unsupported binary update for embedded aggregation." }
            AggregatedModelContent("PYTORCH_STATE_DICT", update)
        }
        val compatible = when (aggregationAlgorithm) {
            "FED_AVG", "FEDERATED_AVERAGING", "WEIGHTED_FED_AVG" -> true
            "FED_AVG_JSON" -> model.format == "JSON"
            in legacyTorchAlgorithms -> model.format == "PYTORCH_STATE_DICT"
            else -> false
        }
        require(compatible) { "Embedded aggregation cannot apply $aggregationAlgorithm to ${model.format}." }
        val uploadedFile = fileUploadClient.upload(
            supportEndpoint = properties.supportEndpoint,
            internalToken = properties.internalToken,
            fileId = aggregatedModelId,
            fileName = model.fileName(aggregatedModelId),
            contentType = model.contentType,
            content = model.bytes
        )

        log.info(
            "Stored embedded aggregated model. trainingJobId={}, roundNumber={}, aggregatedModelId={}, updateCount={}, secureAggregation={}, artifactUri={}, digest={}, sizeBytes={}",
            trainingJobId,
            roundNumber,
            aggregatedModelId,
            artifactRefs.size,
            secureAggregation,
            uploadedFile.artifactUri,
            uploadedFile.digest,
            uploadedFile.sizeBytes
        )
        return EmbeddedAggregationResult(
            modelFormat = model.format,
            artifactUri = uploadedFile.artifactUri,
            registryRef = uploadedFile.registryRef,
            digest = uploadedFile.digest,
            sizeBytes = uploadedFile.sizeBytes?.let(Math::toIntExact)
        )
    }

    private val legacyTorchAlgorithms = setOf(
        "FED_AVG_PYTORCH_STATE_DICT", "PYTORCH_STATE_DICT_FED_AVG",
        "FED_AVG_TORCH_STATE_DICT", "WEIGHTED_FED_AVG_PYTORCH_STATE_DICT"
    )

    private fun looksLikeJson(bytes: ByteArray): Boolean =
        bytes.firstOrNull { !it.toInt().toChar().isWhitespace() } == '{'.code.toByte()
}

data class EmbeddedAggregationResult(
    val modelFormat: String,
    val artifactUri: String,
    val registryRef: String,
    val digest: String,
    val sizeBytes: Int?
)
