package tech.medo.infrastructure.secondary.trainingorchestration.participantexecutionplan.dispatchparticipantexecutionplan

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tech.medo.infrastructure.secondary.runtimeprovisioning.runtimeagentendpointcatalog.RuntimeAgentEndpointResolver
import tech.medo.trainingorchestration.dispatchparticipantexecutionplan.DispatchParticipantExecutionPlanInput
import tech.medo.trainingorchestration.dispatchparticipantexecutionplan.DispatchParticipantExecutionPlanResult
import java.util.UUID

class RuntimeAgentDispatchParticipantExecutionPlanAdapterTest {
    @Test
    fun dispatchesParticipantExecutionPlanToRuntimeAgent() {
        val client = RecordingRuntimeAgentExecutionPlanClient()
        val adapter = RuntimeAgentDispatchParticipantExecutionPlanAdapter(
            client,
            StaticRuntimeAgentEndpointResolver("http://runtime-agent-1:8082")
        )
        val input = input().copy(
            personalizationMode = "LOCAL_ADAPTATION", personalizationScope = "PARTICIPANT",
            personalizedArtifactPolicy = "REGISTER_RUNTIME_LOCAL", personalizationMetric = "ACCURACY",
            personalizationTargetType = "PARTICIPANT", personalizationTargetId = input().runtimeId,
            personalizedBaseModelId = UUID.randomUUID(), personalizedBaseModelArtifactUri = "file:///runtime/previous.pt",
            personalizedBaseModelArtifactDigest = "sha256:" + "a".repeat(64)
        )

        val result = adapter.execute(input)

        assertTrue(result is DispatchParticipantExecutionPlanResult.Succeeded)
        assertEquals("http://runtime-agent-1:8082", client.endpoint)
        assertEquals(input.executionPlanId, client.request?.executionPlanId)
        assertEquals(input.executionSessionId, client.request?.executionSessionId)
        assertEquals(input.trainingJobId, client.request?.trainingJobId)
        assertEquals(input.trainingRunConfigurationId, client.request?.trainingRunConfigurationId)
        assertEquals(input.featureSchemaId, client.request?.featureSchemaId)
        assertEquals(input.datasetId, client.request?.datasetId)
        assertEquals(input.roundId, client.request?.roundId)
        assertEquals(input.roundNumber, client.request?.roundNumber)
        assertEquals(input.runtimeId, client.request?.runtimeId)
        assertEquals(input.organizationId, client.request?.organizationId)
        assertEquals(input.baseModelId, client.request?.baseModelId)
        assertEquals(input.baseModelArtifactUri, client.request?.baseModelArtifactUri)
        assertEquals(input.baseModelRegistryRef, client.request?.baseModelRegistryRef)
        assertEquals(input.baseModelPlugin, client.request?.baseModelPlugin)
        assertEquals(input.baseModelFormat, client.request?.baseModelFormat)
        assertEquals(input.baseModelArtifactDigest, client.request?.baseModelArtifactDigest)
        assertEquals(input.baseModelSignatureUri, client.request?.baseModelSignatureUri)
        assertEquals(input.runtimeEngineProfileId, client.request?.runtimeEngineProfileId)
        assertEquals(input.runtimeEngineProfileName, client.request?.runtimeEngineProfileName)
        assertEquals(input.runtimeEnginePluginProfile, client.request?.runtimeEnginePluginProfile)
        assertEquals(input.runtimeEngineImage, client.request?.runtimeEngineImage)
        assertEquals(input.runtimeEngineImageDigest, client.request?.runtimeEngineImageDigest)
        assertEquals(input.secureAggregationRequired, client.request?.secureAggregationRequired)
        assertEquals(input.secureAggregationSessionId, client.request?.secureAggregationSessionId)
        assertEquals(input.encryptionScheme, client.request?.encryptionScheme)
        assertEquals(input.publicKeyVersion, client.request?.publicKeyVersion)
        assertEquals(input.publicKeyRef, client.request?.publicKeyRef)
        assertEquals(input.encryptedParameterScale, client.request?.encryptedParameterScale)
        assertEquals(input.personalizationMode, client.request?.personalizationMode)
        assertEquals(input.personalizationScope, client.request?.personalizationScope)
        assertEquals(input.personalizedArtifactPolicy, client.request?.personalizedArtifactPolicy)
        assertEquals(input.personalizationTargetId, client.request?.personalizationTargetId)
        assertEquals(input.personalizedBaseModelId, client.request?.personalizedBaseModelId)
        assertEquals(input.personalizedBaseModelArtifactUri, client.request?.personalizedBaseModelArtifactUri)
        assertEquals(input.personalizedBaseModelArtifactDigest, client.request?.personalizedBaseModelArtifactDigest)
    }

    private class RecordingRuntimeAgentExecutionPlanClient : RuntimeAgentExecutionPlanClient {
        var endpoint: String? = null
        var request: ReceiveParticipantExecutionPlanRequest? = null

        override fun receiveParticipantExecutionPlan(
            endpoint: String,
            request: ReceiveParticipantExecutionPlanRequest
        ): ReceiveParticipantExecutionPlanResponse {
            this.endpoint = endpoint
            this.request = request
            return ReceiveParticipantExecutionPlanResponse(executionPlanId = request.executionPlanId)
        }
    }

    private class StaticRuntimeAgentEndpointResolver(
        private val endpoint: String?
    ) : RuntimeAgentEndpointResolver {
        override fun resolveConnectedEndpoint(runtimeId: UUID): String? = endpoint
    }

    private fun input(): DispatchParticipantExecutionPlanInput =
        DispatchParticipantExecutionPlanInput(
            datasetId = UUID.fromString("dddddddd-dddd-4ddd-8ddd-dddddddddddd"),
            executionPlanId = uuid("11111111-1111-4111-8111-111111111111"),
            executionSessionId = uuid("22222222-2222-4222-8222-222222222222"),
            trainingJobId = uuid("33333333-3333-4333-8333-333333333333"),
            trainingRunConfigurationId = uuid("44444444-4444-4444-8444-444444444444"),
            featureSchemaId = uuid("55555555-5555-4555-8555-555555555555"),
            roundId = uuid("66666666-6666-4666-8666-666666666666"),
            roundNumber = 1,
            runtimeId = uuid("77777777-7777-4777-8777-777777777777"),
            organizationId = uuid("88888888-8888-4888-8888-888888888888"),
            personalizationMode = "GLOBAL_ONLY",
            personalizationScope = "FEDERATION",
            personalizedArtifactPolicy = "NONE",
            personalizationMetric = null,
            minimumPersonalizationLift = null,
            personalizationTargetType = null,
            personalizationTargetId = null,
            personalizationCohortId = null,
            personalizationProfileId = null,
            baseModelId = uuid("99999999-9999-4999-8999-999999999999"),
            baseModelArtifactUri = "oci://registry.example.com/fl/model@sha256:abc",
            baseModelRegistryRef = "oci://registry.example.com/fl",
            modelInputConfig = null,
            baseModelPlugin = "PYTORCH_RESNET_CLASSIFIER",
            baseModelFormat = "ONNX",
            baseModelArtifactDigest = "sha256:abc",
            baseModelSignatureUri = "oci://registry.example.com/fl/model.sig",
            personalizedBaseModelId = null,
            personalizedBaseModelArtifactUri = null,
            personalizedBaseModelArtifactDigest = null,
            runtimeEngineProfileId = uuid("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb"),
            runtimeEngineProfileName = "PyTorch Vision Runtime",
            runtimeEnginePluginProfile = "pytorch-vision",
            runtimeEngineImage = "registry.example.com/runtime-engine:pytorch-vision",
            runtimeEngineImageDigest = "sha256:runtime-engine",
            secureAggregationRequired = true,
            secureAggregationSessionId = uuid("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"),
            encryptionScheme = "PAILLIER",
            publicKeyVersion = "local-dev-v1",
            publicKeyRef = "local://secure-aggregation/public-keys/local-dev-v1",
            encryptedParameterScale = 1000000
        )

    private fun uuid(value: String): UUID = UUID.fromString(value)
}
