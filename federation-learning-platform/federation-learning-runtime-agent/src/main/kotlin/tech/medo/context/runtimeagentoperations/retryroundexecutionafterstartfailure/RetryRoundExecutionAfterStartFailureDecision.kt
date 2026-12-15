package tech.medo.runtimeagentoperations.retryroundexecutionafterstartfailure

import tech.medo.runtimeagentoperations.retryroundexecutionafterstartfailure.RetryRoundExecutionAfterStartFailureCommand

import tech.medo.runtimeagentoperations.retryroundexecutionafterstartfailure.RetryRoundExecutionAfterStartFailureResult
import tech.medo.runtimeagentoperations.events.RoundExecutionStartRetryStartedEvent
import tech.medo.runtimeagentoperations.events.RoundExecutionStartRetryFailedEvent
import tech.medo.runtimeagentoperations.roundexecution.RoundExecutionState


import tech.medo.runtimeagentoperations.domain.states.RoundExecutionStateEnum


interface RetryRoundExecutionAfterStartFailureDecision {
    fun decide(command: RetryRoundExecutionAfterStartFailureCommand, state: RoundExecutionState, portResult: RetryRoundExecutionAfterStartFailureResult, now: java.time.LocalDateTime): List<Any> {
        if (state.currentState != RoundExecutionStateEnum.StartFailed) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.runtimeagentoperations.retryRoundExecutionAfterStartFailure.requiresState",
                args = mapOf(
                    "command" to "RetryRoundExecutionAfterStartFailure",
                    "aggregate" to "RoundExecution",
                    "expectedState" to "StartFailed",
                    "actualState" to state.currentState.toString()
                ),
                message = "RetryRoundExecutionAfterStartFailure requires RoundExecution to be StartFailed."
            )
        }
        return when (portResult) {
                    is RetryRoundExecutionAfterStartFailureResult.Succeeded -> listOf(
            RoundExecutionStartRetryStartedEvent(roundExecutionId = command.roundExecutionId, executionSessionId = command.executionSessionId, executionPlanId = command.executionPlanId, trainingJobId = command.trainingJobId, trainingRunConfigurationId = command.trainingRunConfigurationId, roundId = command.roundId, roundNumber = command.roundNumber, runtimeId = command.runtimeId, datasetId = command.datasetId, organizationId = command.organizationId, featureSchemaId = command.featureSchemaId, baseModelId = command.baseModelId, runtimeEngineJobId = portResult.runtimeEngineJobId, personalizationMode = state.personalizationMode, personalizationScope = state.personalizationScope, personalizedArtifactPolicy = state.personalizedArtifactPolicy, personalizationMetric = state.personalizationMetric, minimumPersonalizationLift = state.minimumPersonalizationLift, personalizationTargetType = state.personalizationTargetType, personalizationTargetId = state.personalizationTargetId, personalizationCohortId = state.personalizationCohortId, personalizationProfileId = state.personalizationProfileId, secureAggregationRequired = requireNotNull(state.secureAggregationRequired) { "secureAggregationRequired is required from state." }, secureAggregationSessionId = state.secureAggregationSessionId, encryptionScheme = state.encryptionScheme, publicKeyVersion = state.publicKeyVersion, retryReason = command.retryReason)
            )
                    is RetryRoundExecutionAfterStartFailureResult.Rejected -> listOf(RoundExecutionStartRetryFailedEvent(roundExecutionId = command.roundExecutionId, executionSessionId = command.executionSessionId, executionPlanId = command.executionPlanId, trainingJobId = command.trainingJobId, trainingRunConfigurationId = command.trainingRunConfigurationId, roundId = command.roundId, roundNumber = command.roundNumber, runtimeId = command.runtimeId, datasetId = command.datasetId, organizationId = command.organizationId, featureSchemaId = command.featureSchemaId, baseModelId = command.baseModelId, runtimeEngineJobId = portResult.runtimeEngineJobId, retryReason = command.retryReason, failureReason = portResult.failureReason))
                    is RetryRoundExecutionAfterStartFailureResult.Unavailable -> listOf(RoundExecutionStartRetryFailedEvent(roundExecutionId = command.roundExecutionId, executionSessionId = command.executionSessionId, executionPlanId = command.executionPlanId, trainingJobId = command.trainingJobId, trainingRunConfigurationId = command.trainingRunConfigurationId, roundId = command.roundId, roundNumber = command.roundNumber, runtimeId = command.runtimeId, datasetId = command.datasetId, organizationId = command.organizationId, featureSchemaId = command.featureSchemaId, baseModelId = command.baseModelId, runtimeEngineJobId = null, retryReason = command.retryReason, failureReason = portResult.failureReason))
                }
    }
}
