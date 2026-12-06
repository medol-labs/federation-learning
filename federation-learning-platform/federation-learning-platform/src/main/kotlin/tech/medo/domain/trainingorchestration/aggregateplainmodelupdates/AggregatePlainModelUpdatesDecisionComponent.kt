package tech.medo.domain.trainingorchestration.aggregateplainmodelupdates

import org.springframework.stereotype.Component
import tech.medo.domain.trainingorchestration.hasParticipantAggregates
import tech.medo.infrastructure.secondary.trainingorchestration.traininground.aggregateplainmodelupdates.ParticipantAggregateStore
import tech.medo.trainingorchestration.events.PersonalizedModelResultRecordedEvent
import tech.medo.trainingorchestration.aggregateplainmodelupdates.AggregatePlainModelUpdatesDecision
import tech.medo.trainingorchestration.aggregateplainmodelupdates.AggregatePlainModelUpdatesCommand
import tech.medo.trainingorchestration.aggregateplainmodelupdates.AggregatePlainModelUpdatesResult
import tech.medo.trainingorchestration.traininground.TrainingRoundState
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelRepository
import java.time.LocalDateTime

@Component
class AggregatePlainModelUpdatesDecisionComponent(
    private val configurations: TrainingRunConfigurationCatalogReadModelRepository,
    private val participantAggregates: ParticipantAggregateStore,
) : AggregatePlainModelUpdatesDecision {
    override fun decide(
        command: AggregatePlainModelUpdatesCommand,
        state: TrainingRoundState,
        portResult: AggregatePlainModelUpdatesResult,
        now: LocalDateTime,
    ): List<Any> {
        if (portResult !is AggregatePlainModelUpdatesResult.Succeeded) {
            return super.decide(command, state, portResult, now)
        }
        val configuration = requireNotNull(configurations.findProjectionById(command.trainingRunConfigurationId)) {
            "Training configuration is required to identify the aggregated model plugin."
        }
        val plugin = requireNotNull(configuration.initialModelPlugin?.takeIf { it.isNotBlank() }) {
            "Training configuration must provide initialModelPlugin."
        }
        require(command.modelPlugin.isBlank() || command.modelPlugin == plugin) {
            "Aggregated model plugin must match the training configuration."
        }
        val completed = super.decide(command.copy(modelPlugin = plugin), state, portResult, now)
        if (!hasParticipantAggregates(command.aggregationAlgorithm)) return completed

        val owners = state.acceptedRuntimeIds.toSet()
        check(owners.isNotEmpty() && owners.size == command.modelUpdateArtifactRefs.size) {
            "Accepted runtime owners must match the number of aggregated updates."
        }
        return completed + owners.map { owner ->
            val artifact = checkNotNull(participantAggregates.find(command.aggregatedModelId, owner)) {
                "Missing participant aggregate for model ${command.aggregatedModelId}, runtime $owner."
            }
            PersonalizedModelResultRecordedEvent(
                personalizedModelId = artifact.fileId, modelUpdateSubmissionId = null,
                trainingJobId = command.trainingJobId, trainingRunConfigurationId = command.trainingRunConfigurationId,
                roundId = command.roundId, roundNumber = command.roundNumber, runtimeId = owner,
                featureSchemaId = command.featureSchemaId, personalizationScope = "PARTICIPANT",
                personalizationTargetType = "PARTICIPANT", personalizationTargetId = owner,
                personalizedModelStorageLocation = "PLATFORM_MANAGED", platformManagedArtifactRef = artifact.uri,
                personalizedModelArtifactRef = artifact.uri, personalizedModelArtifactDigest = artifact.digest,
                personalizationMode = configuration.personalizationMode, personalizedArtifactPolicy = null,
                personalizationMetric = null, minimumPersonalizationLift = null, personalizationCohortId = null,
                personalizationProfileId = null, personalizedMetricsArtifactRef = null, personalizedAccuracy = null,
                personalizationLift = null,
            )
        }
    }
}
