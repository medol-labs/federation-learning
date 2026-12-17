package tech.medo.domain.trainingorchestration.completetrainingjob

import org.springframework.stereotype.Component
import tech.medo.trainingorchestration.completetrainingjob.CompleteTrainingJobDecision
import tech.medo.trainingorchestration.completetrainingjob.CompleteTrainingJobCommand
import tech.medo.trainingorchestration.domain.states.TrainingJobStateEnum
import tech.medo.trainingorchestration.trainingjob.TrainingJobState

@Component
class CompleteTrainingJobDecisionComponent : CompleteTrainingJobDecision {
    override fun decide(command: CompleteTrainingJobCommand, state: TrainingJobState): List<Any> {
        if (state.currentState == TrainingJobStateEnum.Completed) return emptyList()
        require(state.currentState != TrainingJobStateEnum.Failed && state.currentState != TrainingJobStateEnum.Canceled) {
            "Cannot complete a ${state.currentState} training job"
        }
        require(state.trainingJobId == command.trainingJobId && state.finalRoundId == command.finalRoundId &&
            state.finalModelId == command.finalModelId && state.finalEvaluationReportId == command.finalEvaluationReportId &&
            state.finalModelArtifactDigest == command.finalModelArtifactDigest &&
            state.finalGlobalAccuracy?.compareTo(command.finalGlobalAccuracy) == 0 &&
            state.trainingJobObjective == command.trainingJobObjective && state.stopReason == command.stopReason) {
            "Completion requires the selected checkpoint of this training job"
        }
        return super.decide(command, state)
    }
}
