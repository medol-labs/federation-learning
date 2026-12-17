package tech.medo.infrastructure.secondary.trainingorchestration

import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.UUID
import org.axonframework.messaging.eventhandling.EventMessage
import org.springframework.context.annotation.Primary
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import tech.medo.trainingorchestration.events.*
import tech.medo.trainingorchestration.trainingroundprogress.*

// One fact per business ID, not per delivery. Replaying a delivery cannot inflate a counter.
@Entity
@Table(name = "round_progress_fact", indexes = [Index(columnList = "round_id")])
class RoundProgressFact(
    @Id val id: UUID,
    val roundId: UUID,
    val outcome: String,
    val reason: String? = null,
    val runtimeId: UUID? = null,
)

interface RoundProgressFacts : JpaRepository<RoundProgressFact, UUID> {
    fun findAllByRoundIdOrderById(roundId: UUID): List<RoundProgressFact>
}

@Component
@Primary
@Transactional
class RoundProgressUpdater(
    private val refs: tech.medo.infrastructure.secondary.references.ProjectionReferences,
    private val rows: TrainingRoundProgressReadModelRepository,
    private val facts: RoundProgressFacts,
    private val reports: ExecutionReports,
) : DefaultTrainingRoundProgressReadModelProjectionUpdater(rows) {
    override fun update(event: tech.medo.datasetgovernance.events.FeatureSchemaDefinedEvent, message: EventMessage) {
        refs.fill("training_round_progress", "feature_schema_id", event.featureSchemaId, "feature_domain", event.featureDomain)
        refs.fill("training_round_progress", "feature_schema_id", event.featureSchemaId, "feature_schema_version", event.version)
    }

    override fun update(event: TrainingRoundParticipantsSelectedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId, event.roundId) {
            failureReason = null
            failedAt = null
        }
    }

    override fun update(event: TrainingRoundParticipantSelectionFailedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId, event.roundId) {
            val time = LocalDateTime.ofInstant(message.timestamp(), ZoneOffset.UTC)
            failedAt = time
        }
    }

    override fun update(event: TrainingRoundStartedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId, event.roundId) {
            val time = LocalDateTime.ofInstant(message.timestamp(), ZoneOffset.UTC)
            roundStartedAt = time
        }
    }

    override fun update(event: TrainingRoundStartFailedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId, event.roundId) {
            val time = LocalDateTime.ofInstant(message.timestamp(), ZoneOffset.UTC)
            failedAt = time
        }
    }

    override fun update(event: ParticipantExecutionPlanDispatchedEvent, message: EventMessage) {
        super.update(event, message)
        record(event.roundId, event.executionPlanId, "Dispatched", runtimeId = event.runtimeId)
        refresh(event.trainingJobId, event.roundId)
    }

    override fun update(event: ModelUpdateSubmissionReceivedEvent, message: EventMessage) {
        super.update(event, message)
        record(event.roundId, event.modelUpdateSubmissionId, "Submitted")
        refresh(event.trainingJobId, event.roundId)
    }

    override fun update(event: ModelUpdateSubmissionAcceptedEvent, message: EventMessage) {
        super.update(event, message)
        record(event.roundId, event.modelUpdateSubmissionId, "Accepted", runtimeId = event.runtimeId)
        refresh(event.trainingJobId, event.roundId) {
            aggregationReady = event.plainAggregationReady
        }
    }

    override fun update(event: ModelUpdateSubmissionRejectedEvent, message: EventMessage) {
        super.update(event, message)
        record(event.roundId, event.modelUpdateSubmissionId, "Rejected", event.rejectionReason, event.runtimeId)
        refresh(event.trainingJobId, event.roundId)
    }

    override fun update(event: PlainModelAggregationFailedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId, event.roundId) {
            val time = LocalDateTime.ofInstant(message.timestamp(), ZoneOffset.UTC)
            failedAt = time
        }
    }

    override fun update(event: SecureAggregationRequestedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId, event.roundId) {
            secureAggregationStatus = "Requested"
        }
    }

    override fun update(event: GlobalModelUpdatedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId, event.roundId)
    }

    override fun update(event: GlobalModelEvaluationFailedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId, event.roundId) {
            if (event.evaluationRetryAllowed) state = tech.medo.trainingorchestration.domain.states.TrainingRoundStateEnum.EvaluatingGlobalModel
            evaluationComplete = false
            failureReason = event.failureReason
        }
    }

    override fun update(event: GlobalModelEvaluationRetryRequestedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId, event.roundId) { failureReason = null }
    }

    override fun update(event: GlobalModelEvaluationSubmittedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId, event.roundId) {
            val time = LocalDateTime.ofInstant(message.timestamp(), ZoneOffset.UTC)
            evaluationSubmittedAt = time
            failureReason = null
            evaluationComplete = true
        }
    }

    override fun update(event: TrainingRoundCompletedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId, event.roundId) {
            evaluationComplete = true
        }
    }

    override fun update(event: TrainingRoundFailedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId, event.roundId)
    }

    override fun update(event: ParticipantExecutionStatusRecordedEvent, message: EventMessage) {
        val key = TrainingRoundProgressReadModelKey(event.trainingJobId, event.roundId)
        val round = rows.findProjectionById(key) ?: return
        if (round.roundNumber != event.roundNumber || round.selectedParticipants.none {
                it.runtimeId == event.runtimeId && it.organizationId == event.organizationId
            }) return
        if (!reports.existsById(event.reportId)) reports.save(event.fact())
        refresh(event.trainingJobId, event.roundId)
    }

    private fun record(roundId: UUID, source: UUID, outcome: String, reason: String? = null, runtimeId: UUID? = null) {
        val kind = if (outcome == "Dispatched") "plan" else "submission"
        val id = factId(roundId, kind, source)
        if (outcome == "Submitted" && facts.existsById(id)) return
        facts.save(RoundProgressFact(id, roundId, outcome, reason, runtimeId))
    }

    private fun refresh(job: UUID, round: UUID, change: TrainingRoundProgressReadModelProjection.() -> Unit = {}) {
        val row = checkNotNull(rows.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = job, roundId = round)))
        row.change()
        if (row.featureDomain.isNullOrBlank() || row.featureSchemaVersion.isNullOrBlank()) {
            refs.schema(row.featureSchemaId)?.let {
                if (row.featureDomain.isNullOrBlank()) row.featureDomain = it["feature_domain"] as? String
                if (row.featureSchemaVersion.isNullOrBlank()) row.featureSchemaVersion = it["version"] as? String
            }
        }
        val roundFacts = facts.findAllByRoundIdOrderById(round)
        row.summarize(roundFacts)
        row.executionSummary(reports.findAllByRoundIdOrderByOccurredAtAscSourceSequenceAsc(round), roundFacts)
        rows.save(row)
    }
}

internal fun TrainingRoundProgressReadModelProjection.summarize(facts: List<RoundProgressFact>) {
    executionPlanDispatchedCount = facts.count { it.outcome == "Dispatched" }
    val submissions = facts.filter { it.outcome != "Dispatched" }
    val accepted = maxOf(acceptedModelUpdateCount ?: 0, submissions.count { it.outcome == "Accepted" })
    submittedModelUpdateCount = maxOf(submissions.size, accepted)
    acceptedUpdateCount = accepted
    rejectedUpdateCount = submissions.count { it.outcome == "Rejected" }
    pendingUpdateCount = submissions.count { it.outcome == "Submitted" }
    rejectedUpdateReasons = submissions.mapNotNull { it.reason }
    targetRuntimeCount = selectedRuntimeCount
    quorumMet = minimumNodesPerRound?.takeIf { it > 0 }?.let { accepted >= it }
    quorumStatus = quorumMet?.let { if (it) "Met" else "Pending" }
    val target = selectedRuntimeCount ?: 0
    currentPhase = state?.name
    blockedReason = if (currentPhase in setOf("Failed", "EvaluatingGlobalModel")) failureReason else null
    nextAction = when (currentPhase) {
        "ParticipantsSelected" -> "StartTrainingRound"
        "Running" -> if (aggregationReady == true) "AggregateUpdates" else "CollectUpdates"
        "EvaluatingGlobalModel" -> if (failureReason != null) "RetryGlobalModelEvaluation" else "EvaluateGlobalModel"
        else -> null
    }
    progressPercent = when {
        currentPhase == "Completed" -> 100
        target > 0 -> (100L * accepted / target).toInt().coerceIn(0, 99)
        else -> 0
    }
}
