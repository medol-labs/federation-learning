package tech.medo.infrastructure.secondary.trainingorchestration.participantexecutionplan.dispatchparticipantexecutionplan

import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import tech.medo.shared.security.InternalTokenAuthenticationFilter
import tech.medo.shared.security.MedolSecurityProperties
import java.util.UUID
import java.math.BigDecimal

interface RuntimeAgentExecutionPlanClient {
    fun receiveParticipantExecutionPlan(
        endpoint: String,
        request: ReceiveParticipantExecutionPlanRequest
    ): ReceiveParticipantExecutionPlanResponse
}

@Component
class RestClientRuntimeAgentExecutionPlanClient(
    restClientBuilder: RestClient.Builder,
    private val securityProperties: MedolSecurityProperties,
) : RuntimeAgentExecutionPlanClient {
    private val restClient = restClientBuilder.build()

    override fun receiveParticipantExecutionPlan(
        endpoint: String,
        request: ReceiveParticipantExecutionPlanRequest
    ): ReceiveParticipantExecutionPlanResponse {
        val baseUrl = endpoint.trim().removeSuffix("/")
        require(baseUrl.isNotBlank()) {
            "runtime agent endpoint is required to dispatch participant execution plans."
        }

        return restClient.post()
            .uri("$baseUrl/roundexecution/receiveparticipantexecutionplan")
            .headers { headers ->
                val token = securityProperties.internalToken.trim()
                if (token.isNotBlank()) {
                    headers.set(InternalTokenAuthenticationFilter.INTERNAL_TOKEN_HEADER, token)
                }
            }
            .body(request)
            .retrieve()
            .body(ReceiveParticipantExecutionPlanResponse::class.java)
            ?: ReceiveParticipantExecutionPlanResponse()
    }
}

data class ReceiveParticipantExecutionPlanRequest(
    val executionPlanId: UUID,
    val roundExecutionId: UUID,
    val executionSessionId: UUID,
    val trainingJobId: UUID,
    val trainingRunConfigurationId: UUID,
    val featureSchemaId: UUID,
    val roundId: UUID,
    val roundNumber: Int,
    val runtimeId: UUID,
    val datasetId: UUID,
    val organizationId: UUID,
    val baseModelId: UUID,
    val baseModelArtifactUri: String,
    val baseModelRegistryRef: String,
    val baseModelPlugin: String,
    val modelInputConfig: String? = null,
    val baseModelFormat: String,
    val baseModelArtifactDigest: String,
    val baseModelSignatureUri: String?,
    val runtimeEngineProfileId: UUID,
    val runtimeEngineProfileName: String?,
    val runtimeEnginePluginProfile: String,
    val runtimeEngineImage: String,
    val runtimeEngineImageDigest: String?,
    val secureAggregationRequired: Boolean,
    val secureAggregationSessionId: UUID?,
    val encryptionScheme: String?,
    val publicKeyVersion: String?,
    val publicKeyRef: String?,
    val encryptedParameterScale: Int?,
    val personalizationMode: String? = null,
    val personalizationScope: String? = null,
    val personalizedArtifactPolicy: String? = null,
    val personalizationMetric: String? = null,
    val minimumPersonalizationLift: BigDecimal? = null,
    val personalizationTargetType: String? = null,
    val personalizationTargetId: UUID? = null,
    val personalizationCohortId: UUID? = null,
    val personalizationProfileId: UUID? = null,
    val personalizedBaseModelId: UUID? = null,
    val personalizedBaseModelArtifactUri: String? = null,
    val personalizedBaseModelArtifactDigest: String? = null
)

data class ReceiveParticipantExecutionPlanResponse(
    val executionPlanId: UUID? = null,
    val roundExecutionId: UUID? = null,
    val executionSessionId: UUID? = null,
    val trainingJobId: UUID? = null,
    val trainingRunConfigurationId: UUID? = null,
    val featureSchemaId: UUID? = null,
    val roundId: UUID? = null,
    val roundNumber: Int? = null,
    val runtimeId: UUID? = null,
    val organizationId: UUID? = null,
    val baseModelId: UUID? = null,
    val baseModelArtifactUri: String? = null,
    val baseModelRegistryRef: String? = null,
    val baseModelFormat: String? = null,
    val baseModelArtifactDigest: String? = null,
    val baseModelSignatureUri: String? = null,
    val secureAggregationRequired: Boolean? = null,
    val secureAggregationSessionId: UUID? = null,
    val encryptionScheme: String? = null,
    val publicKeyVersion: String? = null,
    val publicKeyRef: String? = null,
    val encryptedParameterScale: Int? = null
)
