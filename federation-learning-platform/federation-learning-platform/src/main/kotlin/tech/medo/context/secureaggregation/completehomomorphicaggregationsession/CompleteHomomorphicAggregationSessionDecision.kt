package tech.medo.secureaggregation.completehomomorphicaggregationsession

import tech.medo.secureaggregation.completehomomorphicaggregationsession.CompleteHomomorphicAggregationSessionCommand

import tech.medo.secureaggregation.completehomomorphicaggregationsession.CompleteHomomorphicAggregationSessionResult
import tech.medo.secureaggregation.events.SecureAggregationCompletedEvent
import tech.medo.secureaggregation.events.SecureAggregationFailedEvent
import tech.medo.secureaggregation.secureaggregationsession.SecureAggregationSessionState





interface CompleteHomomorphicAggregationSessionDecision {
    fun decide(command: CompleteHomomorphicAggregationSessionCommand, state: SecureAggregationSessionState, portResult: CompleteHomomorphicAggregationSessionResult, now: java.time.LocalDateTime): List<Any> {
        // TODO: validate domain rules against state before appending events.
        return when (portResult) {
                    is CompleteHomomorphicAggregationSessionResult.Succeeded -> listOf(
            SecureAggregationCompletedEvent(secureAggregationSessionId = command.secureAggregationSessionId, trainingJobId = command.trainingJobId, trainingRunConfigurationId = command.trainingRunConfigurationId, trainingJobObjective = command.trainingJobObjective, featureSchemaId = command.featureSchemaId, roundId = command.roundId, roundNumber = command.roundNumber, maxRounds = command.maxRounds, minimumAccuracy = command.minimumAccuracy, modelPlugin = command.modelPlugin, aggregatedModelId = command.aggregatedModelId, aggregatedModelName = portResult.aggregatedModelName, aggregatedModelVersion = portResult.aggregatedModelVersion, aggregatedModelDescription = portResult.aggregatedModelDescription, modelSourceType = portResult.modelSourceType, aggregatedModelArtifactUri = portResult.aggregatedModelArtifactUri, aggregatedModelRegistryRef = portResult.aggregatedModelRegistryRef, modelFormat = portResult.modelFormat, modelArtifactDigest = portResult.modelArtifactDigest, aggregatedModelSignatureUri = portResult.aggregatedModelSignatureUri, aggregatedModelSizeBytes = portResult.aggregatedModelSizeBytes)
            )
                    is CompleteHomomorphicAggregationSessionResult.Rejected -> listOf(SecureAggregationFailedEvent(secureAggregationSessionId = command.secureAggregationSessionId, failureReason = portResult.failureReason))
                    is CompleteHomomorphicAggregationSessionResult.Unavailable -> listOf(SecureAggregationFailedEvent(secureAggregationSessionId = command.secureAggregationSessionId, failureReason = portResult.failureReason))
                }
    }
}
