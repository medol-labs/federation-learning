package tech.medo.datasetgovernance.recordruntimedatasetapproval

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tech.medo.datasetgovernance.recordruntimedatasetapproval.RecordRuntimeDatasetApprovalCommand
import tech.medo.datasetgovernance.events.RuntimeDatasetApprovalRecordedEvent
import java.util.UUID
import java.time.LocalDateTime
import org.springframework.format.annotation.DateTimeFormat
import com.fasterxml.jackson.annotation.JsonFormat

class RecordRuntimeDatasetApprovalDecisionTest {
    @Test
    fun Recordapprovalrevocation() {


        val command = RecordRuntimeDatasetApprovalCommand(
            reportId = UUID.nameUUIDFromBytes("report-1".toByteArray()),
            organizationId = java.util.UUID.randomUUID(),
            sourceOccurredAt = java.time.LocalDateTime.now(),
            sourceSequence = "1",
            datasetId = java.util.UUID.randomUUID(),
            approvalStatus = "ApprovalRevoked"
        )

        val events = (object : RecordRuntimeDatasetApprovalDecision {}).decide(
            command
        )

        val event = events.filterIsInstance<RuntimeDatasetApprovalRecordedEvent>().single()
        assertEquals(UUID.nameUUIDFromBytes("report-1".toByteArray()), event.reportId)
        assertEquals(command.organizationId, event.organizationId)
        assertEquals(command.sourceOccurredAt, event.sourceOccurredAt)
        assertEquals("1", event.sourceSequence)
        assertEquals(command.datasetId, event.datasetId)
        assertEquals("ApprovalRevoked", event.approvalStatus)
    }
}
