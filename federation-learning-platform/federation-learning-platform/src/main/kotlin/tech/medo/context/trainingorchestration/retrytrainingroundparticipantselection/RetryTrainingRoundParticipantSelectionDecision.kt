package tech.medo.trainingorchestration.retrytrainingroundparticipantselection

import tech.medo.trainingorchestration.retrytrainingroundparticipantselection.RetryTrainingRoundParticipantSelectionCommand


import tech.medo.trainingorchestration.events.TrainingRoundParticipantSelectionRetryRequestedEvent
import tech.medo.trainingorchestration.traininground.TrainingRoundState





interface RetryTrainingRoundParticipantSelectionDecision {
    fun decide(command: RetryTrainingRoundParticipantSelectionCommand, state: TrainingRoundState): List<Any> {
        // TODO: validate domain rules against state before appending events.
        return listOf(
            TrainingRoundParticipantSelectionRetryRequestedEvent(trainingJobId = command.trainingJobId, roundId = command.roundId, previousRoundNumber = state.previousRoundNumber, federationId = requireNotNull(state.federationId) { "federationId is required from state." }, federationName = state.federationName, trainingRunConfigurationId = requireNotNull(state.trainingRunConfigurationId) { "trainingRunConfigurationId is required from state." }, configurationName = state.configurationName, featureSchemaId = requireNotNull(state.featureSchemaId) { "featureSchemaId is required from state." }, featureDomain = state.featureDomain, featureSchemaVersion = state.featureSchemaVersion, trainingJobObjective = requireNotNull(state.trainingJobObjective) { "trainingJobObjective is required from state." })
        )
    }
}
