package tech.medo.infrastructure.secondary.trainingorchestration

import java.util.UUID
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import tech.medo.trainingorchestration.trainingroundprogress.TrainingRoundProgressReadModelProjection

class RoundProgressTest {
    @Test
    fun countsPlansSeparatelyFromSubmissionsAndDoesNotInventExecutionResults() {
        val round = UUID.randomUUID()
        val row = TrainingRoundProgressReadModelProjection().apply {
            selectedRuntimeCount = 3
            minimumNodesPerRound = 2
        }
        val facts = listOf("Dispatched", "Submitted", "Accepted", "Rejected").map {
            RoundProgressFact(UUID.randomUUID(), round, it, if (it == "Rejected") "invalid update" else null)
        }
        repeat(2) { row.summarize(facts) }
        assertEquals(1, row.executionPlanDispatchedCount)
        assertEquals(3, row.submittedModelUpdateCount)
        assertEquals(1, row.acceptedUpdateCount)
        assertEquals(1, row.pendingUpdateCount)
        assertEquals(1, row.rejectedUpdateCount)
        assertEquals(listOf("invalid update"), row.rejectedUpdateReasons)
        assertEquals(false, row.quorumMet)
        assertNull(row.roundExecutionStartedCount)
        assertNull(row.completedRoundExecutionCount)
    }
}
