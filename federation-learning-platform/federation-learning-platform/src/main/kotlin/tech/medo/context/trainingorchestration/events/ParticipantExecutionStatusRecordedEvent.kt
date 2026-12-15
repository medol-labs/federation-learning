package tech.medo.trainingorchestration.events

import org.axonframework.eventsourcing.annotation.EventTag
import org.axonframework.messaging.eventhandling.annotation.Event
import java.util.UUID;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import com.fasterxml.jackson.annotation.JsonFormat;



@Event
data class ParticipantExecutionStatusRecordedEvent(
    @EventTag(key = "reportId")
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
)
