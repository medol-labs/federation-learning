package tech.medo.datasetgovernance.runtimedatasetapprovalreport

import java.util.UUID;


data class RuntimeDatasetApprovalReportSelection(
    val reportId: UUID
)

object RuntimeDatasetApprovalReportTags {
    const val REPORT_ID = "reportId"
}

object RuntimeDatasetApprovalReportMetadata {
    val concepts = listOf("RuntimeDatasetApprovalReport")
}
