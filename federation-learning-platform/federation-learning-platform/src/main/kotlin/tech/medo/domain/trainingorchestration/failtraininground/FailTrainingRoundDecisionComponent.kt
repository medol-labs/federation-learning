package tech.medo.domain.trainingorchestration.failtraininground

import org.springframework.stereotype.Component
import tech.medo.trainingorchestration.failtraininground.*
import tech.medo.trainingorchestration.traininground.TrainingRoundState
import tech.medo.trainingorchestration.domain.states.TrainingRoundStateEnum

@Component
class FailTrainingRoundDecisionComponent : FailTrainingRoundDecision {
    override fun decide(command: FailTrainingRoundCommand, state: TrainingRoundState): List<Any> {
        if (state.currentState != TrainingRoundStateEnum.Running) return emptyList()
        if (state.trainingJobId != command.trainingJobId || state.roundId != command.roundId) return emptyList()
        val minimum = state.minimumNodesPerRound ?: return emptyList()
        if ((state.acceptedModelUpdateCount ?: 0) >= minimum) return emptyList()
        return super.decide(command, state)
    }
}
