package tech.medo.datasetgovernance.recordruntimedatasetapproval

import tech.medo.datasetgovernance.recordruntimedatasetapproval.RecordRuntimeDatasetApprovalCommand


import tech.medo.datasetgovernance.events.RuntimeDatasetApprovalRecordedEvent
import tech.medo.datasetgovernance.runtimedatasetapprovalreport.RuntimeDatasetApprovalReportState





interface RecordRuntimeDatasetApprovalDecision {
    fun decide(command: RecordRuntimeDatasetApprovalCommand): List<Any> {
        return listOf(
            RuntimeDatasetApprovalRecordedEvent(reportId = command.reportId, organizationId = command.organizationId, sourceOccurredAt = command.sourceOccurredAt, sourceSequence = command.sourceSequence, datasetId = command.datasetId, approvalStatus = command.approvalStatus)
        )
    }
}
