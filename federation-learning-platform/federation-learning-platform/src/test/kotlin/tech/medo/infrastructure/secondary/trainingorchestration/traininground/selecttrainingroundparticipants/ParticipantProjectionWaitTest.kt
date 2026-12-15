package tech.medo.infrastructure.secondary.trainingorchestration.traininground.selecttrainingroundparticipants

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ParticipantProjectionWaitTest {
    private fun snapshot(count: Int) =
        TrainingRoundParticipantSelection(2, count.toLong(), count.toLong(), 0, count, count, emptyList())

    @Test
    fun readySelectionDoesNotWait() {
        assertEquals(snapshot(2), awaitParticipantProjection(2, { error("Unexpected wait") }) { snapshot(2) })
    }

    @Test
    fun delayedApprovalUsesFreshSnapshot() {
        val counts = listOf(1, 1, 2).iterator()
        val selected = awaitParticipantProjection(2, {}) { snapshot(counts.next()) }
        assertEquals(snapshot(2), selected)
    }

    @Test
    fun insufficientParticipantsStillFailQuorumAfterBoundedWait() {
        var waited = 0L
        val selected = awaitParticipantProjection(2, { waited += it }) { snapshot(1) }
        assertEquals(3100L, waited)
        assertEquals(snapshot(1), selected)
    }
}
