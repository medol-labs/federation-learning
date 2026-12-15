package tech.medo.datasetgovernance.runtimedatasetapprovalreport

import org.axonframework.eventsourcing.annotation.EventCriteriaBuilder
import org.axonframework.eventsourcing.annotation.EventSourcingHandler
import org.axonframework.eventsourcing.annotation.reflection.EntityCreator
import org.axonframework.extension.spring.stereotype.EventSourced
import org.axonframework.messaging.eventstreaming.EventCriteria
import org.axonframework.messaging.eventstreaming.Tag
import tech.medo.datasetgovernance.events.RuntimeDatasetApprovalRecordedEvent
import tech.medo.datasetgovernance.domain.states.RuntimeDatasetApprovalReportStateEnum

import java.util.UUID;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import com.fasterxml.jackson.annotation.JsonFormat;


@EventSourced(idType = UUID::class, tagKey = RuntimeDatasetApprovalReportTags.REPORT_ID)
class RuntimeDatasetApprovalReportState @EntityCreator constructor() {

    var currentState: RuntimeDatasetApprovalReportStateEnum? = null
    var reportId: UUID? = null
    var organizationId: UUID? = null
    var sourceOccurredAt: LocalDateTime? = null
    var sourceSequence: String? = null
    var datasetId: UUID? = null
    var approvalStatus: String? = null

    @EventSourcingHandler
    fun evolve(event: RuntimeDatasetApprovalRecordedEvent): RuntimeDatasetApprovalReportState = apply {
        currentState = RuntimeDatasetApprovalReportStateEnum.Recorded
        reportId = event.reportId
        organizationId = event.organizationId
        sourceOccurredAt = event.sourceOccurredAt
        sourceSequence = event.sourceSequence
        datasetId = event.datasetId
        approvalStatus = event.approvalStatus
    }
}
