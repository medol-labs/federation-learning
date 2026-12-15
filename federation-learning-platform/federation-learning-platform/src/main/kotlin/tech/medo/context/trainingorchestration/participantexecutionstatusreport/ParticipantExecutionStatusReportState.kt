package tech.medo.trainingorchestration.participantexecutionstatusreport

import org.axonframework.eventsourcing.annotation.EventCriteriaBuilder
import org.axonframework.eventsourcing.annotation.EventSourcingHandler
import org.axonframework.eventsourcing.annotation.reflection.EntityCreator
import org.axonframework.extension.spring.stereotype.EventSourced
import org.axonframework.messaging.eventstreaming.EventCriteria
import org.axonframework.messaging.eventstreaming.Tag
import tech.medo.trainingorchestration.events.ParticipantExecutionStatusRecordedEvent
import tech.medo.trainingorchestration.domain.states.ParticipantExecutionStatusReportStateEnum

import java.util.UUID;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import com.fasterxml.jackson.annotation.JsonFormat;


@EventSourced(idType = UUID::class, tagKey = ParticipantExecutionStatusReportTags.REPORT_ID)
class ParticipantExecutionStatusReportState @EntityCreator constructor() {

    var currentState: ParticipantExecutionStatusReportStateEnum? = null
    var reportId: UUID? = null
    var organizationId: UUID? = null
    var sourceOccurredAt: LocalDateTime? = null
    var sourceSequence: String? = null
    var trainingJobId: UUID? = null
    var roundId: UUID? = null
    var roundNumber: Int? = null
    var runtimeId: UUID? = null
    var executionPlanId: UUID? = null
    var roundExecutionId: UUID? = null
    var runtimeEngineJobId: String? = null
    var executionStatus: String? = null
    var failureReason: String? = null

    @EventSourcingHandler
    fun evolve(event: ParticipantExecutionStatusRecordedEvent): ParticipantExecutionStatusReportState = apply {
        currentState = ParticipantExecutionStatusReportStateEnum.Recorded
        reportId = event.reportId
        organizationId = event.organizationId
        sourceOccurredAt = event.sourceOccurredAt
        sourceSequence = event.sourceSequence
        trainingJobId = event.trainingJobId
        roundId = event.roundId
        roundNumber = event.roundNumber
        runtimeId = event.runtimeId
        executionPlanId = event.executionPlanId
        roundExecutionId = event.roundExecutionId
        runtimeEngineJobId = event.runtimeEngineJobId
        executionStatus = event.executionStatus
        failureReason = event.failureReason
    }
}
