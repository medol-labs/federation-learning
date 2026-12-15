package tech.medo.datasetgovernance.recordruntimedatasetapproval

import org.axonframework.messaging.commandhandling.annotation.Command
import org.axonframework.modelling.annotation.TargetEntityId
import tech.medo.datasetgovernance.runtimedatasetapprovalreport.RuntimeDatasetApprovalReportSelection
import java.util.UUID;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import com.fasterxml.jackson.annotation.JsonFormat;


@Command
data class RecordRuntimeDatasetApprovalCommand(
    val reportId: UUID,
    val organizationId: UUID,
    val sourceOccurredAt: LocalDateTime,
    val sourceSequence: String,
    val datasetId: UUID,
    val approvalStatus: String
) {

    @TargetEntityId
    val selection: RuntimeDatasetApprovalReportSelection = RuntimeDatasetApprovalReportSelection(reportId = reportId)



}
