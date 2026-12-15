package tech.medo.trainingorchestration.participantexecutionstatusreport

import java.util.UUID;


data class ParticipantExecutionStatusReportSelection(
    val reportId: UUID
)

object ParticipantExecutionStatusReportTags {
    const val REPORT_ID = "reportId"
}

object ParticipantExecutionStatusReportMetadata {
    val concepts = listOf("ParticipantExecutionStatusReport")
}
