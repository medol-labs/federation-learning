package tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.completehomomorphicaggregationsession

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import tech.medo.secureaggregation.completehomomorphicaggregationsession.CompleteHomomorphicAggregationSessionInput
import tech.medo.secureaggregation.completehomomorphicaggregationsession.CompleteHomomorphicAggregationSessionResult
import tech.medo.secureaggregation.completehomomorphicaggregationsession.CompleteHomomorphicAggregationSessionService
import org.springframework.beans.factory.annotation.Value
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import com.fasterxml.jackson.databind.ObjectMapper

@Component
class RuntimeEngineCompleteHomomorphicAggregationSessionAdapter(
    private val fileUploadClient: AggregatedModelFileUploadClient,
    private val properties: AggregationRuntimeProperties,
    @Value("\${secure-aggregation.finalized-model-directory:}") private val finalizedDirectory: String,
    private val mapper: ObjectMapper,
    private val custody: tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.preparehomomorphicencryptioncontext.SessionCustodyClient,
    @Value("\${secure-aggregation.confirmed-lost-legacy-sessions:}") confirmedLostLegacySessions: String = ""
) : CompleteHomomorphicAggregationSessionService {
    private val log = LoggerFactory.getLogger(javaClass)
    private val confirmedLost = confirmedLostLegacySessions.split(',').filter { it.isNotBlank() }
        .map { java.util.UUID.fromString(it.trim()) }.toSet()

    override fun supports(input: CompleteHomomorphicAggregationSessionInput): Boolean = properties.enabled

    override fun execute(
        input: CompleteHomomorphicAggregationSessionInput
    ): CompleteHomomorphicAggregationSessionResult {
        require(input.encryptedUpdateArtifactRefs.isNotEmpty()) {
            "At least one managed model update artifact is required for aggregation."
        }
        check(finalizedDirectory.isNotBlank()) { "No trusted finalized model directory configured." }
        val sealedDigest = try {
            custody.complete(input.secureAggregationSessionId)
        } catch (ex: org.springframework.web.client.HttpClientErrorException.NotFound) {
            if (input.secureAggregationSessionId !in confirmedLost || !input.encryptedUpdateArtifactRefs.all {
                    val uri = java.net.URI.create(it)
                    uri.scheme in setOf("http", "https") && uri.host != null &&
                        uri.path.matches(Regex("/api/files/[0-9a-fA-F-]{36}/content"))
                }) throw ex
            log.warn("Unrecoverable legacy aggregation: session={}, job={}, round={}",
                input.secureAggregationSessionId, input.trainingJobId, input.roundId)
            return CompleteHomomorphicAggregationSessionResult.Rejected(
                "Operator confirmed legacy session has no recoverable custody key or participant receipts; no global model was published."
            )
        }
        val directory = Path.of(finalizedDirectory, input.secureAggregationSessionId.toString())
        val receipt = mapper.readTree(Files.readAllBytes(directory.resolve("receipt.json")))
        require(receipt.path("sessionId").asText() == input.secureAggregationSessionId.toString() &&
            receipt.path("roundId").asText() == input.roundId.toString() &&
            receipt.path("format").asText() == "PYTORCH_STATE_DICT" &&
            receipt.path("artifactType").asText() == "DECRYPTED_GLOBAL_MODEL") {
            "Finalized model receipt does not match this secure session."
        }
        val model = AggregatedModelContent("PYTORCH_STATE_DICT", Files.readAllBytes(directory.resolve("model.pt")))
        val digest = MessageDigest.getInstance("SHA-256").digest(model.bytes).joinToString("") { "%02x".format(it) }
        require(model.bytes.isNotEmpty() && sealedDigest == digest && receipt.path("sha256").asText() == digest) { "Finalized model digest mismatch." }
        val uploadedFile = fileUploadClient.upload(
            supportEndpoint = properties.supportEndpoint,
            internalToken = properties.internalToken,
            fileId = input.aggregatedModelId,
            fileName = model.fileName(input.aggregatedModelId),
            contentType = model.contentType,
            content = model.bytes
        )

        check(uploadedFile.fileId == input.aggregatedModelId && uploadedFile.digest.removePrefix("sha256:") == digest) {
            "Stored global model does not match the finalized artifact."
        }
        log.info(
            "Stored aggregated global model. jobId={}, aggregatedModelId={}, artifactUri={}, digest={}, sizeBytes={}",
            input.secureAggregationSessionId,
            input.aggregatedModelId,
            uploadedFile.artifactUri,
            uploadedFile.digest,
            uploadedFile.sizeBytes
        )
        return CompleteHomomorphicAggregationSessionResult.Succeeded(
            aggregatedModelName = "training-${input.trainingJobId}",
            aggregatedModelVersion = "round-${input.roundNumber}",
            aggregatedModelDescription = "Federated global model produced by training job ${input.trainingJobId}, round ${input.roundNumber}.",
            modelSourceType = "FEDERATED_TRAINING",
            aggregatedModelArtifactUri = uploadedFile.artifactUri,
            aggregatedModelRegistryRef = uploadedFile.registryRef,
            modelFormat = model.format,
            modelArtifactDigest = uploadedFile.digest,
            aggregatedModelSignatureUri = null,
            aggregatedModelSizeBytes = uploadedFile.sizeBytes?.let(Math::toIntExact)
        )
    }
}
