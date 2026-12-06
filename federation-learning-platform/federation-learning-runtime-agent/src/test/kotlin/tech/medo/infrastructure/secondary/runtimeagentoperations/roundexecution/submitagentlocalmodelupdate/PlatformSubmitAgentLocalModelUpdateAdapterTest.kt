package tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.submitagentlocalmodelupdate

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.startroundexecution.LocalRuntimeEngineProperties
import tech.medo.runtimeagentoperations.submitagentlocalmodelupdate.SubmitAgentLocalModelUpdateInput
import tech.medo.runtimeagentoperations.submitagentlocalmodelupdate.SubmitAgentLocalModelUpdateResult
import java.math.BigDecimal
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID

class PlatformSubmitAgentLocalModelUpdateAdapterTest {
    @Test
    fun forwardsPersonalizedMetadataWithoutUploadingRuntimeLocalWeights(@TempDir tempDir: Path) {
        val artifact = tempDir.resolve("update.json")
        Files.writeString(artifact, "{}")
        val request = input(artifactRef = artifact.toString()).copy(
            personalizationMode = "LOCAL_ADAPTATION", personalizationScope = "PARTICIPANT",
            personalizedArtifactPolicy = "REGISTER_RUNTIME_LOCAL", personalizedArtifactAvailable = true,
            personalizationTargetType = "PARTICIPANT", personalizationTargetId = UUID.randomUUID(),
            personalizedModelId = UUID.randomUUID(), personalizedModelArtifactRef = "file:///runtime/personalized.pt",
            personalizedModelArtifactDigest = "sha256:" + "a".repeat(64),
            personalizedMetricsArtifactRef = "file:///runtime/metrics.json",
            personalizedAccuracy = BigDecimal("0.8"), personalizationLift = BigDecimal("0.1")
        )
        val client = RecordingClient()
        val uploads = RecordingFileUploadClient()
        adapter(client, uploads).execute(request)
        val sent = client.requests.single()
        assertEquals(request.personalizationMode, sent.personalizationMode)
        assertEquals(request.personalizationTargetId, sent.personalizationTargetId)
        assertEquals(request.personalizedModelId, sent.personalizedModelId)
        assertEquals(request.personalizedModelArtifactRef, sent.personalizedModelArtifactRef)
        assertEquals(request.personalizedModelArtifactDigest, sent.personalizedModelArtifactDigest)
        assertEquals(request.personalizationLift, sent.personalizationLift)
        assertEquals(listOf(artifact), uploads.paths)
    }

    @Test
    fun submitsLocalModelUpdateToPlatformWithCalculatedDigest(@TempDir tempDir: Path) {
        val artifactPath = tempDir.resolve("job-1/local-runtime/local_update.json")
        Files.createDirectories(artifactPath.parent)
        Files.writeString(artifactPath, """{"weights":[0.1,0.2],"bias":0.3}""")
        val client = RecordingClient()
        val fileUploadClient = RecordingFileUploadClient()
        val adapter = adapter(
            client = client,
            fileUploadClient = fileUploadClient,
            runtimeEngineProperties = LocalRuntimeEngineProperties(
                runtimeRoot = "/workspace/tmp/runtime-engine",
                runtimeRootHostRoot = tempDir.toString()
            )
        )

        val result = adapter.execute(
            input(
                artifactRef = "/workspace/tmp/runtime-engine/job-1/local-runtime/local_update.json",
                artifactDigest = "sha256:" + "a".repeat(64),
                secureAggregationRequired = true, updateProtectionType = "HOMOMORPHIC_ENCRYPTED"
            )
        )

        assertTrue(result is SubmitAgentLocalModelUpdateResult.Succeeded)
        val request = client.requests.single()
        assertEquals(UUID.fromString("11111111-1111-4111-8111-111111111111"), request.modelUpdateSubmissionId)
        assertTrue(request.secureAggregationRequired)
        assertEquals(UUID.fromString("cccccccc-cccc-4ccc-8ccc-cccccccccccc"), request.secureAggregationSessionId)
        assertEquals("PAILLIER", request.encryptionScheme)
        assertEquals("local-dev-v1", request.publicKeyVersion)
        assertEquals("custody://sessions/${request.secureAggregationSessionId}/updates/${request.runtimeId}", request.artifactRef)
        assertEquals("sha256:" + "a".repeat(64), request.artifactDigest)
        assertEquals("HOMOMORPHIC_ENCRYPTED", request.updateProtectionType)
        assertEquals(BigDecimal("0.125"), request.trainingLoss)
        assertTrue(fileUploadClient.paths.isEmpty())
    }

    @Test
    fun usesStoredArtifactDigestAsTheCanonicalDigest(@TempDir tempDir: Path) {
        val artifactPath = tempDir.resolve("local_update.json")
        Files.writeString(artifactPath, "{}")
        val client = RecordingClient()
        val adapter = adapter(client = client, fileUploadClient = RecordingFileUploadClient())

        adapter.execute(input(artifactRef = artifactPath.toString(), artifactDigest = "sha256:provided"))

        assertEquals("sha256:stored", client.requests.single().artifactDigest)
    }

    @Test
    fun uploadsWeightsAndSubmitsPortableDescriptor(@TempDir tempDir: Path) {
        val descriptorPath = tempDir.resolve("job-1/local-runtime/local_update.json")
        val weightArtifactPath = tempDir.resolve("job-1/local-runtime/model_state_dict.pt")
        Files.createDirectories(descriptorPath.parent)
        Files.writeString(
            descriptorPath,
            """{"weightArtifact":"/workspace/tmp/runtime-engine/job-1/local-runtime/model_state_dict.pt","format":"PYTORCH_STATE_DICT","train_size":3}"""
        )
        Files.writeString(weightArtifactPath, "pt-state-dict")
        val fileUploadClient = RecordingFileUploadClient()
        val adapter = adapter(
            client = RecordingClient(),
            fileUploadClient = fileUploadClient,
            runtimeEngineProperties = LocalRuntimeEngineProperties(
                runtimeRoot = "/workspace/tmp/runtime-engine",
                runtimeRootHostRoot = tempDir.toString()
            )
        )

        adapter.execute(
            input(
                artifactRef = "/workspace/tmp/runtime-engine/job-1/local-runtime/local_update.json",
                secureAggregationRequired = false,
                secureAggregationSessionId = null,
                encryptionScheme = null,
                publicKeyVersion = null,
                updateProtectionType = "PLAIN"
            )
        )

        assertEquals(weightArtifactPath, fileUploadClient.paths.first())
        assertEquals(2, fileUploadClient.paths.size)
        val descriptor = ObjectMapper().readTree(fileUploadClient.contents.last())
        assertTrue(descriptor["weightArtifact"].asText().startsWith("http://support/api/files/"))
        assertEquals(3, descriptor["train_size"].asInt())
    }

    private fun adapter(
        client: PlatformModelUpdateSubmissionClient,
        fileUploadClient: SupportFileUploadClient,
        properties: LocalModelUpdateSubmissionProperties = LocalModelUpdateSubmissionProperties(enabled = true),
        runtimeEngineProperties: LocalRuntimeEngineProperties = LocalRuntimeEngineProperties()
    ): PlatformSubmitAgentLocalModelUpdateAdapter =
        PlatformSubmitAgentLocalModelUpdateAdapter(
            client = client,
            properties = properties,
            runtimeEngineProperties = runtimeEngineProperties,
            fileUploadClient = fileUploadClient,
            objectMapper = ObjectMapper()
        )

    private fun input(
        artifactRef: String = "/tmp/local_update.json",
        artifactDigest: String = "",
        secureAggregationRequired: Boolean = false,
        secureAggregationSessionId: UUID? = UUID.fromString("cccccccc-cccc-4ccc-8ccc-cccccccccccc"),
        encryptionScheme: String? = "PAILLIER",
        publicKeyVersion: String? = "local-dev-v1",
        updateProtectionType: String = "PLAIN"
    ): SubmitAgentLocalModelUpdateInput =
        SubmitAgentLocalModelUpdateInput(
            modelUpdateSubmissionId = UUID.fromString("11111111-1111-4111-8111-111111111111"),
            executionSessionId = UUID.fromString("22222222-2222-4222-8222-222222222222"),
            executionPlanId = UUID.fromString("33333333-3333-4333-8333-333333333333"),
            roundExecutionId = UUID.fromString("44444444-4444-4444-8444-444444444444"),
            trainingJobId = UUID.fromString("55555555-5555-4555-8555-555555555555"),
            trainingRunConfigurationId = UUID.fromString("66666666-6666-4666-8666-666666666666"),
            roundId = UUID.fromString("77777777-7777-4777-8777-777777777777"),
            runtimeId = UUID.fromString("88888888-8888-4888-8888-888888888888"),
            featureSchemaId = UUID.fromString("99999999-9999-4999-8999-999999999999"),
            personalizationMode = "GLOBAL_ONLY",
            personalizationScope = "FEDERATION",
            personalizedArtifactPolicy = "NONE",
            personalizationMetric = null,
            minimumPersonalizationLift = BigDecimal.ZERO,
            personalizationTargetType = null,
            personalizationTargetId = null,
            personalizationCohortId = null,
            personalizationProfileId = null,
            secureAggregationRequired = secureAggregationRequired,
            secureAggregationSessionId = secureAggregationSessionId,
            encryptionScheme = encryptionScheme,
            publicKeyVersion = publicKeyVersion,
            runtimeEngineJobId = "runtime-engine-job-1",
            localModelId = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"),
            updateArtifactId = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb"),
            artifactRef = artifactRef,
            artifactDigest = artifactDigest,
            updateProtectionType = updateProtectionType,
            trainingLoss = BigDecimal("0.125"),
            personalizedArtifactAvailable = false,
            personalizedModelId = null,
            personalizedModelArtifactRef = null,
            personalizedModelArtifactDigest = null,
            personalizedMetricsArtifactRef = null,
            personalizedAccuracy = null,
            personalizationLift = null
        )

    private class RecordingClient : PlatformModelUpdateSubmissionClient {
        val requests = mutableListOf<SubmitModelUpdateSubmissionRequest>()

        override fun submitModelUpdateSubmission(
            request: SubmitModelUpdateSubmissionRequest
        ): SubmitModelUpdateSubmissionResponse {
            requests += request
            return SubmitModelUpdateSubmissionResponse(modelUpdateSubmissionId = request.modelUpdateSubmissionId)
        }
    }

    private class RecordingFileUploadClient : SupportFileUploadClient {
        val paths = mutableListOf<Path>()
        val contents = mutableListOf<ByteArray>()

        override fun upload(fileId: UUID, path: Path): UploadedFile {
            paths.add(path)
            contents.add(Files.readAllBytes(path))
            return UploadedFile(
                fileId = fileId,
                fileLocation = "http://support/api/files/$fileId/content",
                originalFileName = path.fileName.toString(),
                contentType = "application/json",
                sizeBytes = Files.size(path),
                checksum = "sha256:stored"
            )
        }
    }
}
