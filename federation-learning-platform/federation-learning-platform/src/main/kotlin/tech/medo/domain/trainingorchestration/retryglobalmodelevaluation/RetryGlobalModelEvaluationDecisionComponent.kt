package tech.medo.domain.trainingorchestration.retryglobalmodelevaluation

import org.springframework.stereotype.Component
import tech.medo.trainingorchestration.domain.states.TrainingRoundStateEnum
import tech.medo.trainingorchestration.events.GlobalModelEvaluationRetryRequestedEvent
import tech.medo.trainingorchestration.retryglobalmodelevaluation.RetryGlobalModelEvaluationCommand
import tech.medo.trainingorchestration.retryglobalmodelevaluation.RetryGlobalModelEvaluationDecision
import tech.medo.trainingorchestration.traininground.TrainingRoundState

@Component
class RetryGlobalModelEvaluationDecisionComponent : RetryGlobalModelEvaluationDecision {
    override fun decide(command: RetryGlobalModelEvaluationCommand, state: TrainingRoundState): List<Any> {
        require(state.trainingJobId == command.trainingJobId && state.roundId == command.roundId &&
            state.currentState == TrainingRoundStateEnum.EvaluatingGlobalModel && state.evaluatedSampleCount == null &&
            state.evaluationRetryAllowed == true && state.evaluationFailures in 1..2) { "Evaluation is not retryable" }
        val request = super.decide(command, state).single() as GlobalModelEvaluationRetryRequestedEvent
        return listOf(request.copy(evaluationRetryAllowed = false))
    }
}
