package tech.medo.infrastructure.secondary.trainingorchestration

import java.time.LocalDateTime
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tech.medo.trainingorchestration.domain.types.TrainingRoundParticipant
import tech.medo.trainingorchestration.trainingroundprogress.TrainingRoundProgressReadModelProjection

class ExecutionReportsTest {
    private val org = UUID.randomUUID()
    private val runtime = UUID.randomUUID()
    private val round = UUID.randomUUID()
    private val plan = UUID.randomUUID()
    private val execution = UUID.randomUUID()
    private val dispatch = RoundProgressFact(factId(round, "plan", plan), round, "Dispatched", runtimeId = runtime)

    private fun summary(vararg statuses: String, minimum: Int = 2) =
        TrainingRoundProgressReadModelProjection().apply {
            currentPhase = "Running"
            quorumStatus = "Pending"
            selectedRuntimeCount = 2
            minimumNodesPerRound = minimum
            selectedParticipants = listOf(TrainingRoundParticipant(org, runtime, UUID.randomUUID(), null, null, null, null))
            val reports = statuses.mapIndexed { index, status ->
                ExecutionReport(UUID.randomUUID(), round, org, runtime, plan, execution, null, status,
                    LocalDateTime.of(2026, 1, 1, 0, 0), index.toLong(), null)
            }
            executionSummary(reports, listOf(dispatch))
        }

    @Test
    fun retryReplacesFailureWithoutCountingAnotherRuntime() {
        val failed = summary("Started", "Failed")
        assertEquals(1, failed.failedRoundExecutionCount)
        assertEquals("Pending", failed.quorumStatus)
        val completed = summary("Started", "Failed", "RuntimeRetryStarted", "Completed", "Completed")
        assertEquals(1, completed.roundExecutionStartedCount)
        assertEquals(1, completed.completedRoundExecutionCount)
        assertEquals(1, completed.retriedRoundExecutionCount)
        assertEquals(0, completed.failedRoundExecutionCount)
    }

    @Test
    fun terminalLossOnlyBreaksQuorumIfTooFewNodesRemain() {
        assertEquals("Pending", summary("PlanRejected", minimum = 1).quorumStatus)
        assertEquals("Lost", summary("PlanRejected").quorumStatus)
        val exhausted = summary("StartFailed", "StartRetryFailed")
        assertEquals(1, exhausted.failedRoundExecutionRetryCount)
        assertEquals("Lost", exhausted.quorumStatus)
    }
}
