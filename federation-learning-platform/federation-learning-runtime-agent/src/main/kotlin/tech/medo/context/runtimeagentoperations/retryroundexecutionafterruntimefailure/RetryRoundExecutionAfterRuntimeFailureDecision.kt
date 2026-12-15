package tech.medo.runtimeagentoperations.retryroundexecutionafterruntimefailure

import tech.medo.runtimeagentoperations.retryroundexecutionafterruntimefailure.RetryRoundExecutionAfterRuntimeFailureCommand

import tech.medo.runtimeagentoperations.retryroundexecutionafterruntimefailure.RetryRoundExecutionAfterRuntimeFailureResult
import tech.medo.runtimeagentoperations.events.RoundExecutionRuntimeRetryStartedEvent
import tech.medo.runtimeagentoperations.events.RoundExecutionRuntimeRetryFailedEvent
import tech.medo.runtimeagentoperations.roundexecution.RoundExecutionState


import tech.medo.runtimeagentoperations.domain.states.RoundExecutionStateEnum


interface RetryRoundExecutionAfterRuntimeFailureDecision {
    fun decide(command: RetryRoundExecutionAfterRuntimeFailureCommand, state: RoundExecutionState, portResult: RetryRoundExecutionAfterRuntimeFailureResult, now: java.time.LocalDateTime): List<Any> {
        if (state.currentState != RoundExecutionStateEnum.Failed) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.runtimeagentoperations.retryRoundExecutionAfterRuntimeFailure.requiresState",
                args = mapOf(
                    "command" to "RetryRoundExecutionAfterRuntimeFailure",
                    "aggregate" to "RoundExecution",
                    "expectedState" to "Failed",
                    "actualState" to state.currentState.toString()
                ),
                message = "RetryRoundExecutionAfterRuntimeFailure requires RoundExecution to be Failed."
            )
        }
        return when (portResult) {
                    is RetryRoundExecutionAfterRuntimeFailureResult.Succeeded -> listOf(
            RoundExecutionRuntimeRetryStartedEvent(roundExecutionId = command.roundExecutionId, executionSessionId = command.executionSessionId, executionPlanId = command.executionPlanId, trainingJobId = command.trainingJobId, trainingRunConfigurationId = command.trainingRunConfigurationId, roundId = command.roundId, roundNumber = command.roundNumber, runtimeId = command.runtimeId, datasetId = command.datasetId, organizationId = command.organizationId, featureSchemaId = command.featureSchemaId, baseModelId = command.baseModelId, runtimeEngineJobId = portResult.runtimeEngineJobId, personalizationMode = state.personalizationMode, personalizationScope = state.personalizationScope, personalizedArtifactPolicy = state.personalizedArtifactPolicy, personalizationMetric = state.personalizationMetric, minimumPersonalizationLift = state.minimumPersonalizationLift, personalizationTargetType = state.personalizationTargetType, personalizationTargetId = state.personalizationTargetId, personalizationCohortId = state.personalizationCohortId, personalizationProfileId = state.personalizationProfileId, secureAggregationRequired = requireNotNull(state.secureAggregationRequired) { "secureAggregationRequired is required from state." }, secureAggregationSessionId = state.secureAggregationSessionId, encryptionScheme = state.encryptionScheme, publicKeyVersion = state.publicKeyVersion, retryReason = command.retryReason)
            )
                    is RetryRoundExecutionAfterRuntimeFailureResult.Rejected -> listOf(RoundExecutionRuntimeRetryFailedEvent(roundExecutionId = command.roundExecutionId, executionSessionId = command.executionSessionId, executionPlanId = command.executionPlanId, trainingJobId = command.trainingJobId, trainingRunConfigurationId = command.trainingRunConfigurationId, roundId = command.roundId, roundNumber = command.roundNumber, runtimeId = command.runtimeId, datasetId = command.datasetId, organizationId = command.organizationId, featureSchemaId = command.featureSchemaId, baseModelId = command.baseModelId, runtimeEngineJobId = portResult.runtimeEngineJobId, retryReason = command.retryReason, failureReason = portResult.failureReason))
                    is RetryRoundExecutionAfterRuntimeFailureResult.Unavailable -> listOf(RoundExecutionRuntimeRetryFailedEvent(roundExecutionId = command.roundExecutionId, executionSessionId = command.executionSessionId, executionPlanId = command.executionPlanId, trainingJobId = command.trainingJobId, trainingRunConfigurationId = command.trainingRunConfigurationId, roundId = command.roundId, roundNumber = command.roundNumber, runtimeId = command.runtimeId, datasetId = command.datasetId, organizationId = command.organizationId, featureSchemaId = command.featureSchemaId, baseModelId = command.baseModelId, runtimeEngineJobId = null, retryReason = command.retryReason, failureReason = portResult.failureReason))
                }
    }
}
