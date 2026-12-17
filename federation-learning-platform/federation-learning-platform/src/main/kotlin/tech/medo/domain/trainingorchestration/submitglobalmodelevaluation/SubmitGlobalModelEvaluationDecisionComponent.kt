package tech.medo.domain.trainingorchestration.submitglobalmodelevaluation

import org.springframework.stereotype.Component
import tech.medo.trainingorchestration.submitglobalmodelevaluation.SubmitGlobalModelEvaluationDecision
import tech.medo.trainingorchestration.submitglobalmodelevaluation.SubmitGlobalModelEvaluationCommand
import tech.medo.trainingorchestration.submitglobalmodelevaluation.SubmitGlobalModelEvaluationResult
import tech.medo.trainingorchestration.traininground.TrainingRoundState
import tech.medo.trainingorchestration.domain.states.TrainingRoundStateEnum
import tech.medo.trainingorchestration.events.GlobalModelEvaluationFailedEvent
import tech.medo.trainingorchestration.events.TrainingJobQualityRejectedEvent
import tech.medo.trainingorchestration.events.TrainingRoundFailedEvent

@Component
class SubmitGlobalModelEvaluationDecisionComponent : SubmitGlobalModelEvaluationDecision {
    override fun decide(command: SubmitGlobalModelEvaluationCommand, state: TrainingRoundState,
                        portResult: SubmitGlobalModelEvaluationResult, now: java.time.LocalDateTime): List<Any> {
        if (state.evaluatedSampleCount != null || state.evaluationRetryAllowed == true ||
            state.currentState == TrainingRoundStateEnum.Failed) return emptyList()
        require(state.currentState == TrainingRoundStateEnum.EvaluatingGlobalModel &&
            state.roundId == command.roundId && state.trainingJobId == command.trainingJobId &&
            state.trainingRunConfigurationId == command.trainingRunConfigurationId &&
            state.featureSchemaId == command.featureSchemaId && state.modelPlugin == command.modelPlugin &&
            state.aggregatedModelId == command.aggregatedModelId && state.modelArtifactDigest == command.modelArtifactDigest &&
            state.roundNumber == command.roundNumber && state.maxRounds == command.maxRounds &&
            state.minimumAccuracy?.compareTo(command.minimumAccuracy) == 0 &&
            state.trainingJobObjective == command.trainingJobObjective &&
            state.aggregatedModelArtifactUri == command.aggregatedModelArtifactUri &&
            state.aggregatedModelRegistryRef == command.aggregatedModelRegistryRef &&
            state.modelFormat == command.modelFormat && state.aggregatedModelSignatureUri == command.aggregatedModelSignatureUri
        ) { "Evaluation does not match the aggregated checkpoint" }
        val failure = when (portResult) {
            is SubmitGlobalModelEvaluationResult.Succeeded -> return super.decide(command, state, portResult, now)
            is SubmitGlobalModelEvaluationResult.Rejected -> portResult.failureReason
            is SubmitGlobalModelEvaluationResult.Unavailable -> portResult.failureReason
        }
        val attempts = (state.evaluationFailures ?: 0) + 1
        val reason = "Evaluation $attempts/3: " + failure.substringBefore("\n").take(180)
        val failed = GlobalModelEvaluationFailedEvent(command.trainingJobId, command.roundId, attempts, attempts < 3, reason)
        if (failed.evaluationRetryAllowed) return listOf(failed)
        return listOf(failed, TrainingRoundFailedEvent(command.trainingJobId, command.trainingRunConfigurationId,
            command.featureSchemaId, command.roundId, requireNotNull(state.selectedRuntimeCount),
            requireNotNull(state.minimumNodesPerRound), reason),
            TrainingJobQualityRejectedEvent(command.trainingJobId, command.roundId, "EVALUATION_FAILED", reason))
    }
}
