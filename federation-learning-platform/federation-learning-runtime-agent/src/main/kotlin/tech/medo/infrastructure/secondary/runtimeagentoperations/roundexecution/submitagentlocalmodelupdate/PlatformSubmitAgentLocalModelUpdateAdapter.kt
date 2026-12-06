package tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.submitagentlocalmodelupdate

import feign.FeignException
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.startroundexecution.LocalRuntimeEngineProperties
import tech.medo.runtimeagentoperations.submitagentlocalmodelupdate.SubmitAgentLocalModelUpdateInput
import tech.medo.runtimeagentoperations.submitagentlocalmodelupdate.SubmitAgentLocalModelUpdateResult
import tech.medo.runtimeagentoperations.submitagentlocalmodelupdate.SubmitAgentLocalModelUpdateService
import java.util.UUID
import java.nio.file.Files
import java.nio.file.Path

@Component
class PlatformSubmitAgentLocalModelUpdateAdapter(
    private val client: PlatformModelUpdateSubmissionClient,
    private val properties: LocalModelUpdateSubmissionProperties,
    private val runtimeEngineProperties: LocalRuntimeEngineProperties,
    private val fileUploadClient: SupportFileUploadClient,
    private val objectMapper: ObjectMapper
) : SubmitAgentLocalModelUpdateService {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun supports(input: SubmitAgentLocalModelUpdateInput): Boolean = properties.enabled

    override fun execute(input: SubmitAgentLocalModelUpdateInput): SubmitAgentLocalModelUpdateResult {
        val (artifactRef, digest) = if (input.secureAggregationRequired) {
            require(input.updateProtectionType == "HOMOMORPHIC_ENCRYPTED" &&
                input.artifactDigest.matches(Regex("sha256:[0-9a-f]{64}"))) { "Missing ciphertext receipt digest" }
            "custody://sessions/${requireNotNull(input.secureAggregationSessionId)}/updates/${input.runtimeId}" to input.artifactDigest
        } else {
            require(input.updateProtectionType == "PLAIN")
            uploadUpdate(input).let { it.artifactUri to it.digest }
        }
        val request = SubmitModelUpdateSubmissionRequest(
            modelUpdateSubmissionId = input.modelUpdateSubmissionId,
            executionSessionId = input.executionSessionId,
            executionPlanId = input.executionPlanId,
            trainingJobId = input.trainingJobId,
            trainingRunConfigurationId = input.trainingRunConfigurationId,
            roundId = input.roundId,
            roundExecutionId = input.roundExecutionId,
            runtimeId = input.runtimeId,
            featureSchemaId = input.featureSchemaId,
            secureAggregationRequired = input.secureAggregationRequired,
            secureAggregationSessionId = input.secureAggregationSessionId,
            encryptionScheme = input.encryptionScheme,
            publicKeyVersion = input.publicKeyVersion,
            localModelId = input.localModelId,
            updateArtifactId = input.updateArtifactId,
            artifactRef = artifactRef,
            artifactDigest = digest,
            updateProtectionType = input.updateProtectionType,
            trainingLoss = input.trainingLoss,
            personalizationMode = input.personalizationMode,
            personalizationScope = input.personalizationScope,
            personalizedArtifactPolicy = input.personalizedArtifactPolicy,
            personalizationMetric = input.personalizationMetric,
            minimumPersonalizationLift = input.minimumPersonalizationLift,
            personalizationTargetType = input.personalizationTargetType,
            personalizationTargetId = input.personalizationTargetId,
            personalizationCohortId = input.personalizationCohortId,
            personalizationProfileId = input.personalizationProfileId,
            personalizedArtifactAvailable = input.personalizedArtifactAvailable,
            personalizedModelId = input.personalizedModelId,
            personalizedModelArtifactRef = input.personalizedModelArtifactRef,
            personalizedModelArtifactDigest = input.personalizedModelArtifactDigest,
            personalizedMetricsArtifactRef = input.personalizedMetricsArtifactRef,
            personalizedAccuracy = input.personalizedAccuracy,
            personalizationLift = input.personalizationLift
        )

        return try {
            log.info(
                "Submitting local model update to platform. trainingJobId={}, roundId={}, roundExecutionId={}, runtimeId={}, secureAggregationRequired={}, updateProtectionType={}, artifactRef={}, artifactDigest={}",
                request.trainingJobId,
                request.roundId,
                request.roundExecutionId,
                request.runtimeId,
                request.secureAggregationRequired,
                request.updateProtectionType,
                request.artifactRef,
                request.artifactDigest
            )
            client.submitModelUpdateSubmission(request)
            SubmitAgentLocalModelUpdateResult.Succeeded()
        } catch (ex: FeignException) {
            val body = ex.contentUTF8().takeIf { it.isNotBlank() } ?: ex.message
            throw IllegalStateException("Platform model update submission failed with status ${ex.status()}: $body", ex)
        } catch (ex: Exception) {
            throw IllegalStateException("Platform model update submission unavailable: ${ex.message ?: ex.javaClass.name}", ex)
        }
    }

    private fun toReadablePath(artifactRef: String): Path {
        val normalizedRef = artifactRef.removePrefix("file://")
        val runtimeRoot = runtimeEngineProperties.runtimeRoot.trimEnd('/')
        val runtimeRootHostRoot = runtimeEngineProperties.runtimeRootHostRoot.trimEnd('/')
        return if (runtimeRoot.isNotBlank() && runtimeRootHostRoot.isNotBlank() && normalizedRef.startsWith("$runtimeRoot/")) {
            Path.of(runtimeRootHostRoot + normalizedRef.removePrefix(runtimeRoot))
        } else {
            Path.of(normalizedRef)
        }
    }

    private fun uploadUpdate(input: SubmitAgentLocalModelUpdateInput): UploadedFile {
        val path = toReadablePath(input.artifactRef)
        require(Files.isRegularFile(path)) { "Local update is not readable: $path" }
        if (!path.fileName.toString().endsWith(".json", true)) {
            return fileUploadClient.upload(input.updateArtifactId, path)
        }
        val descriptor = objectMapper.readTree(path.toFile())
        if (!descriptor.has("weightArtifact") && descriptor.path("format").asText() != "PYTORCH_STATE_DICT") {
            return fileUploadClient.upload(input.updateArtifactId, path)
        }
        val size = descriptor.get("train_size") ?: descriptor.get("trainSize")
        require(size != null && size.isIntegralNumber && size.canConvertToLong() && size.asLong() > 0) {
            "A PyTorch update requires a positive training sample count."
        }
        val weightPath = toReadablePath(descriptor.path("weightArtifact").asText())
        require(Files.isRegularFile(weightPath) && weightPath.toRealPath().parent == path.toRealPath().parent) {
            "Expected a readable weight artifact in the local update directory."
        }
        val weightId = UUID.nameUUIDFromBytes("weights:${input.updateArtifactId}".toByteArray())
        val weights = fileUploadClient.upload(weightId, weightPath)
        val portable = objectMapper.createObjectNode().apply {
            put("format", "PYTORCH_STATE_DICT")
            put("train_size", size.asLong())
            put("runtimeId", input.runtimeId.toString())
            descriptor.get("classes")?.let { labels ->
                require(labels.isArray && labels.all { it.isTextual }) { "Expected ordered class labels." }
                set<com.fasterxml.jackson.databind.JsonNode>("classes", labels)
            }
            put("weightArtifact", weights.artifactUri)
        }
        val directory = Files.createTempDirectory("fl-update-")
        val manifest = directory.resolve("local_update.json")
        try {
            objectMapper.writeValue(manifest.toFile(), portable)
            return fileUploadClient.upload(input.updateArtifactId, manifest)
        } finally {
            Files.deleteIfExists(manifest)
            Files.deleteIfExists(directory)
        }
    }
}
