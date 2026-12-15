package tech.medo.infrastructure.secondary.runtimeagentoperations.reporting

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import java.time.Duration
import java.time.LocalDateTime
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import tech.medo.shared.application.outbox.MedolOutboxMessage
import tech.medo.shared.application.outbox.MedolOutboxQueue

class PlatformReportDeliveryTest {
    @Test
    fun retriesWithoutChangingReportIdentityOrBlockingOtherReports() {
        val queue = mock(MedolOutboxQueue::class.java)
        fun item(number: Long, name: String) = MedolOutboxMessage().apply {
            sequence = number
            eventId = UUID.randomUUID().toString()
            sourceName = name
            occurredAt = LocalDateTime.of(2026, 1, 1, 1, 2, 3)
            payloadJson = """{"source":"test"}"""
        }
        val approval = item(1, "RuntimeDatasetApproval")
        val execution = item(2, "ParticipantExecutionStatus")
        doReturn(listOf(approval, execution), listOf(approval)).`when`(queue)
            .claimAvailable(anyString(), anyString(), anyInt(), org.mockito.ArgumentMatchers.eq(Duration.ofMinutes(5)) ?: Duration.ZERO)
        val attempts = mutableListOf<ObjectNode>()
        val client = object : PlatformReportClient {
            override fun approval(report: ObjectNode) {
                attempts.add(report)
                if (attempts.size == 1) error("offline")
            }

            override fun execution(report: ObjectNode) {
                assertEquals("2", report["sourceSequence"].asText())
            }
        }
        val delivery = PlatformReportDelivery(queue, ObjectMapper(), client)
        delivery.deliver()
        verify(queue).markFailed(1L, "offline", Int.MAX_VALUE)
        verify(queue).markProcessed(2L)
        verify(queue, never()).markProcessed(1L)
        delivery.deliver()
        verify(queue).markProcessed(1L)
        assertEquals(2, attempts.size)
        assertEquals(attempts.first(), attempts.last())
        assertEquals(UUID.nameUUIDFromBytes(approval.eventId.toByteArray()).toString(), attempts.first()["reportId"].asText())
    }
}
