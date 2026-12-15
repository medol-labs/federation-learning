package tech.medo.domain.trainingorchestration.recordparticipantexecutionstatus

import org.springframework.stereotype.Component
import tech.medo.trainingorchestration.recordparticipantexecutionstatus.RecordParticipantExecutionStatusDecision

@Component
class RecordParticipantExecutionStatusDecisionComponent : RecordParticipantExecutionStatusDecision {
    override fun decide(command: tech.medo.trainingorchestration.recordparticipantexecutionstatus.RecordParticipantExecutionStatusCommand): List<Any> {
        require((command.sourceSequence.toLongOrNull() ?: 0L) > 0)
        require(command.executionStatus in setOf(
            "PlanAccepted", "PlanRejected", "Started", "StartFailed", "Completed", "Failed",
            "StartRetryStarted", "StartRetryFailed", "RuntimeRetryStarted", "RuntimeRetryFailed",
        ))
        return super.decide(command)
    }
}
