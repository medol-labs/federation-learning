package tech.medo.infrastructure.secondary.trainingorchestration

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import java.time.LocalDateTime
import java.util.UUID
import org.springframework.data.jpa.repository.JpaRepository
import tech.medo.trainingorchestration.events.ParticipantExecutionStatusRecordedEvent
import tech.medo.trainingorchestration.trainingroundprogress.TrainingRoundProgressReadModelProjection

@Entity
@Table(name = "participant_execution_history", indexes = [Index(columnList = "round_id")])
class ExecutionReport(
    @Id val reportId: UUID,
    val roundId: UUID,
    val organizationId: UUID,
    val runtimeId: UUID,
    val executionPlanId: UUID,
    val roundExecutionId: UUID,
    val runtimeEngineJobId: String?,
    val status: String,
    val occurredAt: LocalDateTime,
    val sourceSequence: Long,
    @Column(columnDefinition = "text") val failureReason: String?,
)

interface ExecutionReports : JpaRepository<ExecutionReport, UUID> {
    fun findAllByRoundIdOrderByOccurredAtAscSourceSequenceAsc(roundId: UUID): List<ExecutionReport>
}

// Dashboard and round progress have independent Axon checkpoints. Do not depend on their processing order.
@Entity
@Table(name = "dashboard_runtime_start", indexes = [Index(columnList = "round_id")])
class DashboardStart(@Id val id: UUID, val roundId: UUID)

interface DashboardStarts : JpaRepository<DashboardStart, UUID> {
    fun countByRoundId(roundId: UUID): Int
}

internal val startedStatuses = setOf("Started", "StartRetryStarted", "RuntimeRetryStarted", "Completed", "Failed")
private val terminalLosses = setOf("PlanRejected", "StartRetryFailed", "RuntimeRetryFailed")

internal fun ParticipantExecutionStatusRecordedEvent.fact() = ExecutionReport(
    reportId, roundId, organizationId, runtimeId, executionPlanId, roundExecutionId,
    runtimeEngineJobId, executionStatus, sourceOccurredAt, sourceSequence.toLong(), failureReason,
)

internal fun TrainingRoundProgressReadModelProjection.executionSummary(
    reports: List<ExecutionReport>, facts: List<RoundProgressFact>,
) {
    val participants = selectedParticipants.associateBy { it.runtimeId }
    val plans = facts.filter { it.outcome == "Dispatched" }.associateBy { it.id }
    val history = reports.filter {
        participants[it.runtimeId]?.organizationId == it.organizationId &&
            plans[factId(it.roundId, "plan", it.executionPlanId)]?.runtimeId == it.runtimeId
    }
    val latest = history.associateBy { it.runtimeId }
    if (history.isNotEmpty()) {
        roundExecutionStartedCount = history.filter { it.status in startedStatuses }.distinctBy { it.roundExecutionId }.size
        completedRoundExecutionCount = latest.values.count { it.status == "Completed" }
        failedRoundExecutionCount = latest.values.count { it.status.endsWith("Failed") || it.status == "PlanRejected" }
        retriedRoundExecutionCount = history.filter { "Retry" in it.status }.distinctBy { it.roundExecutionId }.size
        failedRoundExecutionRetryCount = latest.values.count { it.status.endsWith("RetryFailed") }
    }
    val unavailable = latest.filterValues { it.status in terminalLosses }.keys +
        facts.filter { it.outcome == "Rejected" }.mapNotNull { it.runtimeId }
    val accepted = facts.filter { it.outcome == "Accepted" }.mapNotNull { it.runtimeId }.toSet()
    val minimum = minimumNodesPerRound ?: return
    val lost = (unavailable - accepted).intersect(participants.keys)
    if (currentPhase == "Running" && quorumMet != true && lost.isNotEmpty() &&
        (selectedRuntimeCount ?: return) - lost.size < minimum) {
        quorumStatus = "Lost"
        blockedReason = "Not enough remaining runtimes for quorum: ${lost.size} unavailable, minimum $minimum"
        nextAction = "FailTrainingRound"
    }
}

internal fun factId(round: UUID, kind: String, source: UUID) =
    UUID.nameUUIDFromBytes("$round:$kind:$source".toByteArray())
