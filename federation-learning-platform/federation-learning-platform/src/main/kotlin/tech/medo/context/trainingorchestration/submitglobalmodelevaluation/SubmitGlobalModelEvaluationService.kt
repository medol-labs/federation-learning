package tech.medo.trainingorchestration.submitglobalmodelevaluation

import java.util.UUID;
import java.math.BigDecimal;
import tech.medo.trainingorchestration.domain.types.GlobalEvaluationMetrics;

interface SubmitGlobalModelEvaluationService {
    fun supports(input: SubmitGlobalModelEvaluationInput): Boolean = true
    fun execute(input: SubmitGlobalModelEvaluationInput): SubmitGlobalModelEvaluationResult
}

data class SubmitGlobalModelEvaluationInput(
    val trainingJobId: UUID,
    val trainingRunConfigurationId: UUID,
    val trainingJobObjective: String,
    val featureSchemaId: UUID,
    val roundId: UUID,
    val roundNumber: Int,
    val maxRounds: Int,
    val minimumAccuracy: BigDecimal,
    val aggregatedModelId: UUID,
    val modelPlugin: String,
    val aggregatedModelArtifactUri: String,
    val aggregatedModelRegistryRef: String,
    val modelFormat: String,
    val modelArtifactDigest: String,
    val aggregatedModelSignatureUri: String?
)

sealed interface SubmitGlobalModelEvaluationResult {
    data class Succeeded(
        val globalAccuracy: BigDecimal,
        val globalFairnessScore: BigDecimal?,
        val validationDatasetVersion: String,
        val validationDatasetDigest: String,
        val evaluatedSampleCount: Int,
        val evaluationTaskType: String?,
        val evaluationMetrics: GlobalEvaluationMetrics?,
        val truePositiveCount: Int?,
        val trueNegativeCount: Int?,
        val falsePositiveCount: Int?,
        val falseNegativeCount: Int?
    ) : SubmitGlobalModelEvaluationResult


    data class Rejected(
        val evaluationFailures: Int,
        val evaluationRetryAllowed: Boolean,
        val failureReason: String
    ) : SubmitGlobalModelEvaluationResult

    data class Unavailable(
        val failureReason: String
    ) : SubmitGlobalModelEvaluationResult
}
