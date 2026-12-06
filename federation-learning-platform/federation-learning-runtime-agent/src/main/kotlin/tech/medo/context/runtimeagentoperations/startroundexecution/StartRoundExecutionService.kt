package tech.medo.runtimeagentoperations.startroundexecution

import java.util.UUID;
import java.math.BigDecimal;

interface StartRoundExecutionService {
    fun supports(input: StartRoundExecutionInput): Boolean = true
    fun execute(input: StartRoundExecutionInput): StartRoundExecutionResult
}

data class StartRoundExecutionInput(
    val roundExecutionId: UUID,
    val executionSessionId: UUID,
    val executionPlanId: UUID,
    val trainingJobId: UUID,
    val trainingRunConfigurationId: UUID,
    val roundId: UUID,
    val roundNumber: Int,
    val runtimeId: UUID,
    val datasetId: UUID?,
    val organizationId: UUID,
    val featureSchemaId: UUID,
    val personalizationMode: String?,
    val personalizationScope: String?,
    val personalizedArtifactPolicy: String?,
    val personalizationMetric: String?,
    val minimumPersonalizationLift: BigDecimal?,
    val personalizationTargetType: String?,
    val personalizationTargetId: UUID?,
    val personalizationCohortId: UUID?,
    val personalizationProfileId: UUID?,
    val baseModelId: UUID,
    val baseModelArtifactUri: String,
    val baseModelRegistryRef: String,
    val modelInputConfig: String?,
    val baseModelPlugin: String,
    val baseModelFormat: String,
    val baseModelArtifactDigest: String,
    val baseModelSignatureUri: String?,
    val personalizedBaseModelId: UUID?,
    val personalizedBaseModelArtifactUri: String?,
    val personalizedBaseModelArtifactDigest: String?,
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
    val encryptedParameterScale: Int?
)

sealed interface StartRoundExecutionResult {
    data class Succeeded(
        val runtimeEngineJobId: String
    ) : StartRoundExecutionResult


    data class Rejected(
        val runtimeEngineJobId: String?,
        val failureReason: String
    ) : StartRoundExecutionResult

    data class Unavailable(
        val failureReason: String
    ) : StartRoundExecutionResult
}
