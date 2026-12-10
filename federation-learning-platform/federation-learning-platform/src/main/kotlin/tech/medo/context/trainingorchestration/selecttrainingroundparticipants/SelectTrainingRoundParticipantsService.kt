package tech.medo.trainingorchestration.selecttrainingroundparticipants

import java.util.UUID;
import java.math.BigDecimal;
import tech.medo.trainingorchestration.domain.types.TrainingRoundParticipant;

interface SelectTrainingRoundParticipantsService {
    fun supports(input: SelectTrainingRoundParticipantsInput): Boolean = true
    fun execute(input: SelectTrainingRoundParticipantsInput): SelectTrainingRoundParticipantsResult
}

data class SelectTrainingRoundParticipantsInput(
    val trainingJobId: UUID,
    val roundId: UUID,
    val previousRoundNumber: Int,
    val federationId: UUID,
    val federationName: String?,
    val trainingRunConfigurationId: UUID,
    val configurationName: String?,
    val featureSchemaId: UUID,
    val featureDomain: String?,
    val featureSchemaVersion: String?,
    val trainingJobObjective: String
)

sealed interface SelectTrainingRoundParticipantsResult {
    data class Succeeded(
        val roundNumber: Int,
        val maxRounds: Int,
        val minimumAccuracy: BigDecimal,
        val aggregationAlgorithm: String,
        val personalizationMode: String?,
        val personalizationScope: String?,
        val personalizedArtifactPolicy: String?,
        val personalizationMetric: String?,
        val minimumPersonalizationLift: BigDecimal?,
        val minimumNodesPerRound: Int,
        val secureAggregationRequired: Boolean,
        val selectedOrganizationIds: List<UUID>,
        val selectedRuntimeIds: List<UUID>,
        val selectedParticipants: List<TrainingRoundParticipant>,
        val selectedOrganizationCount: Int,
        val selectedRuntimeCount: Int
    ) : SelectTrainingRoundParticipantsResult


    data class Rejected(
        val roundNumber: Int,
        val maxRounds: Int,
        val minimumAccuracy: BigDecimal,
        val aggregationAlgorithm: String,
        val personalizationMode: String?,
        val personalizationScope: String?,
        val personalizedArtifactPolicy: String?,
        val personalizationMetric: String?,
        val minimumPersonalizationLift: BigDecimal?,
        val minimumNodesPerRound: Int,
        val secureAggregationRequired: Boolean,
        val selectedOrganizationIds: List<UUID>,
        val selectedRuntimeIds: List<UUID>,
        val selectedParticipants: List<TrainingRoundParticipant>,
        val selectedOrganizationCount: Int,
        val selectedRuntimeCount: Int,
        val failureReason: String
    ) : SelectTrainingRoundParticipantsResult

    data class Unavailable(
        val failureReason: String
    ) : SelectTrainingRoundParticipantsResult
}
