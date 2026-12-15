package tech.medo.trainingorchestration.recordparticipantexecutionstatus

import org.axonframework.messaging.commandhandling.annotation.Command
import org.axonframework.modelling.annotation.TargetEntityId
import tech.medo.trainingorchestration.participantexecutionstatusreport.ParticipantExecutionStatusReportSelection
import java.util.UUID;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import com.fasterxml.jackson.annotation.JsonFormat;


@Command
data class RecordParticipantExecutionStatusCommand(
    val reportId: UUID,
    val organizationId: UUID,
    val sourceOccurredAt: LocalDateTime,
    val sourceSequence: String,
    val trainingJobId: UUID,
    val roundId: UUID,
    val roundNumber: Int,
    val runtimeId: UUID,
    val executionPlanId: UUID,
    val roundExecutionId: UUID,
    val runtimeEngineJobId: String?,
    val executionStatus: String,
    val failureReason: String?
) {

    @TargetEntityId
    val selection: ParticipantExecutionStatusReportSelection = ParticipantExecutionStatusReportSelection(reportId = reportId)



}
