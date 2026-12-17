package tech.medo.trainingorchestration.retryglobalmodelevaluation

import tech.medo.trainingorchestration.retryglobalmodelevaluation.RetryGlobalModelEvaluationCommand


import tech.medo.trainingorchestration.events.GlobalModelEvaluationRetryRequestedEvent
import tech.medo.trainingorchestration.traininground.TrainingRoundState





interface RetryGlobalModelEvaluationDecision {
    fun decide(command: RetryGlobalModelEvaluationCommand, state: TrainingRoundState): List<Any> {
        // TODO: validate domain rules against state before appending events.
        return listOf(
            GlobalModelEvaluationRetryRequestedEvent(trainingJobId = command.trainingJobId, roundId = command.roundId, evaluationRetryAllowed = requireNotNull(state.evaluationRetryAllowed) { "evaluationRetryAllowed is required from state." }, trainingRunConfigurationId = requireNotNull(state.trainingRunConfigurationId) { "trainingRunConfigurationId is required from state." }, trainingJobObjective = requireNotNull(state.trainingJobObjective) { "trainingJobObjective is required from state." }, featureSchemaId = requireNotNull(state.featureSchemaId) { "featureSchemaId is required from state." }, roundNumber = requireNotNull(state.roundNumber) { "roundNumber is required from state." }, maxRounds = requireNotNull(state.maxRounds) { "maxRounds is required from state." }, minimumAccuracy = requireNotNull(state.minimumAccuracy) { "minimumAccuracy is required from state." }, aggregatedModelId = requireNotNull(state.aggregatedModelId) { "aggregatedModelId is required from state." }, modelPlugin = requireNotNull(state.modelPlugin) { "modelPlugin is required from state." }, aggregatedModelArtifactUri = requireNotNull(state.aggregatedModelArtifactUri) { "aggregatedModelArtifactUri is required from state." }, aggregatedModelRegistryRef = requireNotNull(state.aggregatedModelRegistryRef) { "aggregatedModelRegistryRef is required from state." }, modelFormat = requireNotNull(state.modelFormat) { "modelFormat is required from state." }, modelArtifactDigest = requireNotNull(state.modelArtifactDigest) { "modelArtifactDigest is required from state." }, aggregatedModelSignatureUri = state.aggregatedModelSignatureUri)
        )
    }
}
