package tech.medo.domain.trainingorchestration.starttraininground

import org.springframework.stereotype.Component
import tech.medo.trainingorchestration.starttraininground.StartTrainingRoundDecision
import tech.medo.trainingorchestration.starttraininground.StartTrainingRoundCommand
import tech.medo.trainingorchestration.starttraininground.StartTrainingRoundResult
import tech.medo.trainingorchestration.traininground.TrainingRoundState
import tech.medo.trainingorchestration.domain.states.TrainingRoundStateEnum
import tech.medo.infrastructure.secondary.trainingorchestration.traininground.starttraininground.TrainingRoundSlotLookup
import java.time.LocalDateTime

@Component
class StartTrainingRoundDecisionComponent(private val rounds: TrainingRoundSlotLookup) : StartTrainingRoundDecision {
    override fun decide(command: StartTrainingRoundCommand, state: TrainingRoundState, portResult: StartTrainingRoundResult, now: LocalDateTime): List<Any> {
        if (state.currentState in setOf(TrainingRoundStateEnum.Running, TrainingRoundStateEnum.EvaluatingGlobalModel, TrainingRoundStateEnum.Completed)) {
            return emptyList()
        }
        // Before round tags, several physical IDs could be allocated for the same logical slot.
        if (state.currentState == null && rounds.hasStarted(command.trainingJobId, command.roundNumber)) {
            return emptyList()
        }
        return super.decide(command, state, portResult, now)
    }
}
