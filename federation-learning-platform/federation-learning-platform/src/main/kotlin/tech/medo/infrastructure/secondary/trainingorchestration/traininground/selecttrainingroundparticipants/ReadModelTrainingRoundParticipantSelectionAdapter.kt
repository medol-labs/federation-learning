package tech.medo.infrastructure.secondary.trainingorchestration.traininground.selecttrainingroundparticipants

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import tech.medo.trainingorchestration.domain.types.TrainingRoundParticipant
import tech.medo.trainingorchestration.selecttrainingroundparticipants.SelectTrainingRoundParticipantsInput
import tech.medo.trainingorchestration.selecttrainingroundparticipants.SelectTrainingRoundParticipantsResult
import tech.medo.trainingorchestration.selecttrainingroundparticipants.SelectTrainingRoundParticipantsService
import tech.medo.trainingorchestration.trainingjobdashboard.TrainingJobDashboardReadModelRepository
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelRepository
import java.math.BigDecimal
import java.util.UUID

@Component
class ReadModelTrainingRoundParticipantSelectionAdapter(
    private val trainingJobDashboard: TrainingJobDashboardReadModelRepository,
    private val trainingRunConfigurationCatalog: TrainingRunConfigurationCatalogReadModelRepository,
    private val participantQuery: TrainingRoundParticipantQuery
) : SelectTrainingRoundParticipantsService {
    private val log = LoggerFactory.getLogger(ReadModelTrainingRoundParticipantSelectionAdapter::class.java)

    override fun execute(input: SelectTrainingRoundParticipantsInput): SelectTrainingRoundParticipantsResult {
        val trainingJob = trainingJobDashboard.findProjectionById(input.trainingJobId)
        val trainingRunConfigurationId = input.trainingRunConfigurationId
        val trainingRunConfiguration = trainingRunConfigurationCatalog.findProjectionById(trainingRunConfigurationId)
        val federationId = input.federationId
        val featureSchemaId = input.featureSchemaId
        val maxRounds = trainingRunConfiguration?.maxRounds ?: trainingJob?.maxRounds
        val minimumAccuracy = trainingRunConfiguration?.minimumAccuracy
        val aggregationAlgorithm = trainingRunConfiguration?.aggregationAlgorithm
        val personalizationMode = trainingRunConfiguration?.personalizationMode ?: "GLOBAL_ONLY"
        val personalizationScope = trainingRunConfiguration?.personalizationScope ?: "FEDERATION"
        val personalizedArtifactPolicy = trainingRunConfiguration?.personalizedArtifactPolicy ?: "NONE"
        val personalizationMetric = trainingRunConfiguration?.personalizationMetric
        val minimumPersonalizationLift = trainingRunConfiguration?.minimumPersonalizationLift
        val minimumNodesPerRound = trainingRunConfiguration?.minimumNodesPerRound ?: trainingJob?.minimumNodesPerRound
        val secureAggregationRequired = trainingRunConfiguration?.secureAggregationRequired ?: trainingJob?.secureAggregationRequired ?: false

        if (
            maxRounds == null ||
            maxRounds <= 0 ||
            minimumAccuracy == null ||
            aggregationAlgorithm == null ||
            minimumNodesPerRound == null ||
            minimumNodesPerRound <= 0
        ) {
            log.warn(
                "Skip training round participant selection because job context is incomplete. trainingJobId={}, trainingRunConfigurationIdPresent={}, federationIdPresent={}, featureSchemaIdPresent={}, maxRounds={}, minimumAccuracy={}, minimumNodesPerRound={}",
                input.trainingJobId,
                true,
                true,
                true,
                maxRounds,
                minimumAccuracy,
                minimumNodesPerRound
            )
            error("Training job context is incomplete for participant selection.")
        }

        require(input.previousRoundNumber in 0 until maxRounds) { "No successor within configured rounds." }
        val roundNumber = input.previousRoundNumber + 1

        val contextMismatches = buildList {
            if (trainingJob?.trainingRunConfigurationId != null && trainingJob.trainingRunConfigurationId != trainingRunConfigurationId) {
                add("training job trainingRunConfigurationId=${trainingJob.trainingRunConfigurationId}")
            }
            if (trainingJob?.federationId != null && trainingJob.federationId != federationId) {
                add("training job federationId=${trainingJob.federationId}")
            }
            if (trainingRunConfiguration?.federationId != null && trainingRunConfiguration.federationId != federationId) {
                add("training configuration federationId=${trainingRunConfiguration.federationId}")
            }
            if (trainingJob?.featureSchemaId != null && trainingJob.featureSchemaId != featureSchemaId) {
                add("training job featureSchemaId=${trainingJob.featureSchemaId}")
            }
            if (trainingRunConfiguration?.featureSchemaId != null && trainingRunConfiguration.featureSchemaId != featureSchemaId) {
                add("training configuration featureSchemaId=${trainingRunConfiguration.featureSchemaId}")
            }
        }
        if (contextMismatches.isNotEmpty()) {
            val failureReason =
                "Training selection context does not match the submitted federation and feature schema: " +
                    contextMismatches.joinToString()
            log.warn(
                "Training round participant selection failed context validation. trainingJobId={}, federationId={}, featureSchemaId={}, mismatches={}",
                input.trainingJobId,
                federationId,
                featureSchemaId,
                contextMismatches
            )
            return rejected(
                roundNumber = roundNumber,
                maxRounds = maxRounds,
                minimumAccuracy = minimumAccuracy,
                aggregationAlgorithm = aggregationAlgorithm,
                minimumNodesPerRound = minimumNodesPerRound,
                secureAggregationRequired = secureAggregationRequired,
                failureReason = failureReason
            )
        }

        val selection = awaitParticipantProjection(minimumNodesPerRound) {
            participantQuery.select(federationId, featureSchemaId)
        }
        val eligibilityFailure = when {
            selection.joinedCount == 0L ->
                "Federation $federationId has no joined organizations available for participant selection."
            selection.compatibleCount == 0L ->
                "No approved dataset with compatible schema and labels was found for feature schema " +
                    "$featureSchemaId in joined federation organizations."
            selection.activeCount == 0L ->
                "No active runtime identity was found for organizations with compatible datasets."
            else -> null
        }
        if (eligibilityFailure != null) {
            log.warn(
                "Training round participant selection failed. trainingJobId={}, federationId={}, featureSchemaId={}, failureReason={}",
                input.trainingJobId, federationId, featureSchemaId, eligibilityFailure,
            )
            return rejected(
                roundNumber = roundNumber,
                maxRounds = maxRounds,
                minimumAccuracy = minimumAccuracy,
                aggregationAlgorithm = aggregationAlgorithm,
                minimumNodesPerRound = minimumNodesPerRound,
                secureAggregationRequired = secureAggregationRequired,
                failureReason = eligibilityFailure,
            )
        }

        val selectedParticipants = selection.candidates.map { candidate ->
            TrainingRoundParticipant(
                organizationId = candidate.organizationId,
                runtimeId = candidate.runtimeId,
                datasetId = candidate.datasetId,
                personalizationTargetType = personalizationTargetType(personalizationMode, personalizationScope),
                personalizationTargetId = personalizationTargetId(
                    personalizationMode, personalizationScope, candidate.organizationId, candidate.runtimeId,
                ),
                personalizationCohortId = null,
                personalizationProfileId = null,
            )
        }
        val selectedOrganizationIds = selectedParticipants.map { it.organizationId }.distinct()
        val selectedRuntimeIds = selectedParticipants.map { it.runtimeId }

        log.info(
            "Selected training round participants. trainingJobId={}, federationId={}, featureSchemaId={}, joinedOrganizationCount={}, activeRuntimeCount={}, matchingDatasetMetadataCount={}, selectedRuntimeCount={}, minimumNodesPerRound={}",
            input.trainingJobId, federationId, featureSchemaId, selection.joinedCount, selection.activeCount,
            selection.compatibleCount, selection.selectedRuntimeCount, minimumNodesPerRound,
        )

        if (selection.selectedRuntimeCount < minimumNodesPerRound) {
            val failureReason =
                "Selected runtime count ${selection.selectedRuntimeCount} is below minimum nodes per round " +
                    "$minimumNodesPerRound after exact runtime-to-dataset matching. " +
                    "Unmatched dataset runtime count: ${selection.unmatchedCount}."
            log.warn(
                "Training round participant selection failed below quorum. trainingJobId={}, federationId={}, featureSchemaId={}, selectedRuntimeCount={}, minimumNodesPerRound={}, failureReason={}",
                input.trainingJobId,
                federationId,
                featureSchemaId,
                selection.selectedRuntimeCount,
                minimumNodesPerRound,
                failureReason
            )
            return rejected(
                roundNumber = roundNumber,
                maxRounds = maxRounds,
                minimumAccuracy = minimumAccuracy,
                aggregationAlgorithm = aggregationAlgorithm,
                minimumNodesPerRound = minimumNodesPerRound,
                secureAggregationRequired = secureAggregationRequired,
                selectedOrganizationIds = selectedOrganizationIds,
                selectedRuntimeIds = selectedRuntimeIds,
                selectedParticipants = selectedParticipants,
                selectedOrganizationCount = selection.selectedOrganizationCount,
                selectedRuntimeCount = selection.selectedRuntimeCount,
                failureReason = failureReason
            )
        }

        return SelectTrainingRoundParticipantsResult.Succeeded(
            roundNumber = roundNumber,
            maxRounds = maxRounds,
            minimumAccuracy = minimumAccuracy,
            aggregationAlgorithm = aggregationAlgorithm,
            personalizationMode = personalizationMode,
            personalizationScope = personalizationScope,
            personalizedArtifactPolicy = personalizedArtifactPolicy,
            personalizationMetric = personalizationMetric,
            minimumPersonalizationLift = minimumPersonalizationLift,
            minimumNodesPerRound = minimumNodesPerRound,
            secureAggregationRequired = secureAggregationRequired,
            selectedOrganizationIds = selectedOrganizationIds,
            selectedRuntimeIds = selectedRuntimeIds,
            selectedParticipants = selectedParticipants,
            selectedOrganizationCount = selection.selectedOrganizationCount,
            selectedRuntimeCount = selection.selectedRuntimeCount
        )
    }

    private fun personalizationTargetType(personalizationMode: String?, personalizationScope: String?): String? {
        if (personalizationMode.equals("GLOBAL_ONLY", ignoreCase = true)) {
            return null
        }
        return when (personalizationScope?.uppercase()) {
            "PARTICIPANT" -> "PARTICIPANT"
            "ORGANIZATION" -> "ORGANIZATION"
            "COHORT" -> "COHORT"
            else -> null
        }
    }

    private fun personalizationTargetId(
        personalizationMode: String?,
        personalizationScope: String?,
        organizationId: UUID,
        runtimeId: UUID
    ): UUID? {
        if (personalizationMode.equals("GLOBAL_ONLY", ignoreCase = true)) {
            return null
        }
        return when (personalizationScope?.uppercase()) {
            "PARTICIPANT" -> runtimeId
            "ORGANIZATION" -> organizationId
            else -> null
        }
    }

    private fun rejected(
        roundNumber: Int,
        maxRounds: Int,
        minimumAccuracy: BigDecimal,
        aggregationAlgorithm: String,
        personalizationMode: String? = "GLOBAL_ONLY",
        personalizationScope: String? = "FEDERATION",
        personalizedArtifactPolicy: String? = "NONE",
        personalizationMetric: String? = null,
        minimumPersonalizationLift: BigDecimal? = null,
        minimumNodesPerRound: Int,
        secureAggregationRequired: Boolean,
        selectedOrganizationIds: List<UUID> = emptyList(),
        selectedRuntimeIds: List<UUID> = emptyList(),
        selectedParticipants: List<TrainingRoundParticipant> = emptyList(),
        selectedOrganizationCount: Int = selectedOrganizationIds.size,
        selectedRuntimeCount: Int = selectedRuntimeIds.size,
        failureReason: String
    ): SelectTrainingRoundParticipantsResult.Rejected =
        SelectTrainingRoundParticipantsResult.Rejected(
            roundNumber = roundNumber,
            maxRounds = maxRounds,
            minimumAccuracy = minimumAccuracy,
            aggregationAlgorithm = aggregationAlgorithm,
            personalizationMode = personalizationMode,
            personalizationScope = personalizationScope,
            personalizedArtifactPolicy = personalizedArtifactPolicy,
            personalizationMetric = personalizationMetric,
            minimumPersonalizationLift = minimumPersonalizationLift,
            minimumNodesPerRound = minimumNodesPerRound,
            secureAggregationRequired = secureAggregationRequired,
            selectedOrganizationIds = selectedOrganizationIds,
            selectedRuntimeIds = selectedRuntimeIds,
            selectedParticipants = selectedParticipants,
            selectedOrganizationCount = selectedOrganizationCount,
            selectedRuntimeCount = selectedRuntimeCount,
            failureReason = failureReason
        )

}
