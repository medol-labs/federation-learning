package tech.medo.trainingorchestration.completetraininground

import tech.medo.trainingorchestration.completetraininground.CompleteTrainingRoundCommand


import tech.medo.trainingorchestration.events.TrainingRoundCompletedEvent
import tech.medo.trainingorchestration.traininground.TrainingRoundState





interface CompleteTrainingRoundDecision {
    fun decide(command: CompleteTrainingRoundCommand, state: TrainingRoundState): List<Any> {
        // TODO: validate domain rules against state before appending events.
        return listOf(
            TrainingRoundCompletedEvent(trainingJobId = command.trainingJobId, federationId = requireNotNull(state.federationId) { "federationId is required from state." }, trainingRunConfigurationId = command.trainingRunConfigurationId, trainingJobObjective = command.trainingJobObjective, featureSchemaId = command.featureSchemaId, roundId = command.roundId, nextRoundId = java.util.UUID.randomUUID() /* TODO: derive value */, roundNumber = command.roundNumber, maxRounds = command.maxRounds, minimumAccuracy = command.minimumAccuracy, aggregatedModelId = command.aggregatedModelId, modelPlugin = command.modelPlugin, aggregatedModelArtifactUri = command.aggregatedModelArtifactUri, aggregatedModelRegistryRef = command.aggregatedModelRegistryRef, modelFormat = command.modelFormat, modelArtifactDigest = command.modelArtifactDigest, aggregatedModelSignatureUri = command.aggregatedModelSignatureUri, globalAccuracy = command.globalAccuracy, trainingStopped = false /* TODO: derive value */, stopReason = "" /* TODO: derive value */, selectionMetric = "" /* TODO: derive value */, bestScore = null /* TODO: derive value */, bestIteration = null /* TODO: derive value */, bestEvaluationId = null /* TODO: derive value */, bestModelId = null /* TODO: derive value */, bestCheckpointDigest = null /* TODO: derive value */, bestAccuracy = null /* TODO: derive value */)
        )
    }
}
