package tech.medo.trainingorchestration.recordparticipantexecutionstatus

import tech.medo.trainingorchestration.recordparticipantexecutionstatus.RecordParticipantExecutionStatusCommand


import tech.medo.trainingorchestration.events.ParticipantExecutionStatusRecordedEvent
import tech.medo.trainingorchestration.participantexecutionstatusreport.ParticipantExecutionStatusReportState





interface RecordParticipantExecutionStatusDecision {
    fun decide(command: RecordParticipantExecutionStatusCommand): List<Any> {
        return listOf(
            ParticipantExecutionStatusRecordedEvent(reportId = command.reportId, organizationId = command.organizationId, sourceOccurredAt = command.sourceOccurredAt, sourceSequence = command.sourceSequence, trainingJobId = command.trainingJobId, roundId = command.roundId, roundNumber = command.roundNumber, runtimeId = command.runtimeId, executionPlanId = command.executionPlanId, roundExecutionId = command.roundExecutionId, runtimeEngineJobId = command.runtimeEngineJobId, executionStatus = command.executionStatus, failureReason = command.failureReason)
        )
    }
}
