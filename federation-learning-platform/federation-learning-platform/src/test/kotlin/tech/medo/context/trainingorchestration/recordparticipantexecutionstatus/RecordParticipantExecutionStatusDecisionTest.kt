package tech.medo.trainingorchestration.recordparticipantexecutionstatus

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tech.medo.trainingorchestration.recordparticipantexecutionstatus.RecordParticipantExecutionStatusCommand
import tech.medo.trainingorchestration.events.ParticipantExecutionStatusRecordedEvent
import java.util.UUID
import java.time.LocalDateTime
import org.springframework.format.annotation.DateTimeFormat
import com.fasterxml.jackson.annotation.JsonFormat

class RecordParticipantExecutionStatusDecisionTest {
    @Test
    fun Recordexecutioncompletion() {


        val command = RecordParticipantExecutionStatusCommand(
            reportId = UUID.nameUUIDFromBytes("report-2".toByteArray()),
            organizationId = java.util.UUID.randomUUID(),
            sourceOccurredAt = java.time.LocalDateTime.now(),
            sourceSequence = "1",
            trainingJobId = java.util.UUID.randomUUID(),
            roundId = java.util.UUID.randomUUID(),
            roundNumber = 0,
            runtimeId = java.util.UUID.randomUUID(),
            executionPlanId = java.util.UUID.randomUUID(),
            roundExecutionId = java.util.UUID.randomUUID(),
            runtimeEngineJobId = null,
            executionStatus = "Completed",
            failureReason = null
        )

        val events = (object : RecordParticipantExecutionStatusDecision {}).decide(
            command
        )

        val event = events.filterIsInstance<ParticipantExecutionStatusRecordedEvent>().single()
        assertEquals(UUID.nameUUIDFromBytes("report-2".toByteArray()), event.reportId)
        assertEquals(command.organizationId, event.organizationId)
        assertEquals(command.sourceOccurredAt, event.sourceOccurredAt)
        assertEquals("1", event.sourceSequence)
        assertEquals(command.trainingJobId, event.trainingJobId)
        assertEquals(command.roundId, event.roundId)
        assertEquals(command.roundNumber, event.roundNumber)
        assertEquals(command.runtimeId, event.runtimeId)
        assertEquals(command.executionPlanId, event.executionPlanId)
        assertEquals(command.roundExecutionId, event.roundExecutionId)
        assertEquals(command.runtimeEngineJobId, event.runtimeEngineJobId)
        assertEquals("Completed", event.executionStatus)
        assertEquals(command.failureReason, event.failureReason)
    }
}
