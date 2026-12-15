package tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.startroundexecution

import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.UUID
import org.axonframework.messaging.eventhandling.EventMessage
import org.springframework.context.annotation.Primary
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.runtimeagentoperations.events.*
import tech.medo.runtimeagentoperations.retryroundexecutionafterruntimefailure.*
import tech.medo.runtimeagentoperations.retryroundexecutionafterstartfailure.*
import tech.medo.runtimeagentoperations.roundexecutioncatalog.*
import tech.medo.runtimeagentoperations.startroundexecution.*
import tech.medo.shared.application.metadata.ProjectionMetadata

interface RoundStarter : StartRoundExecutionService {
    override fun execute(input: StartRoundExecutionInput): StartRoundExecutionResult =
        start(input, "round-${input.roundNumber}-${input.executionPlanId}")

    fun start(input: StartRoundExecutionInput, jobId: String): StartRoundExecutionResult
}

@Entity
@Table(name = "accepted_round_plan")
class AcceptedRoundPlan(
    @Id val executionPlanId: UUID,
    @Column(nullable = false, columnDefinition = "text") val payload: String,
)

interface AcceptedRoundPlans : JpaRepository<AcceptedRoundPlan, UUID>

@Component
@Primary
@Transactional
class RoundRetryProjectionUpdater(
    private val reports: tech.medo.infrastructure.secondary.runtimeagentoperations.reporting.PlatformReports,
    private val catalog: RoundExecutionCatalogReadModelRepository,
    private val plans: AcceptedRoundPlans,
    private val mapper: ObjectMapper,
) : DefaultRoundExecutionCatalogReadModelProjectionUpdater(catalog) {
    override fun update(event: ExecutionPlanAcceptedEvent, message: EventMessage) {
        reports.execution(
            message, event.organizationId, event.trainingJobId, event.roundId, event.roundNumber,
            event.runtimeId, event.executionPlanId, event.roundExecutionId, "PlanAccepted",
            null, null,
        )
        plans.save(AcceptedRoundPlan(event.executionPlanId, mapper.writeValueAsString(event)))
        super.update(event, message)
        stamp(event.roundExecutionId, message) { acceptedAt = it }
    }

    override fun update(event: ExecutionPlanReceivedEvent, message: EventMessage) {
        super.update(event, message)
        stamp(event.roundExecutionId, message) { receivedAt = it }
    }

    override fun update(event: ExecutionPlanRejectedEvent, message: EventMessage) {
        reports.execution(
            message, event.organizationId, event.trainingJobId, event.roundId, event.roundNumber,
            event.runtimeId, event.executionPlanId, event.roundExecutionId, "PlanRejected",
            null, event.rejectionReasons.joinToString("; "),
        )
        super.update(event, message)
        stamp(event.roundExecutionId, message) { rejectedAt = it }
    }

    override fun update(event: RoundExecutionStartedEvent, message: EventMessage) {
        reports.execution(
            message, event.organizationId, event.trainingJobId, event.roundId, event.roundNumber,
            event.runtimeId, event.executionPlanId, event.roundExecutionId, "Started",
            event.runtimeEngineJobId, null,
        )
        super.update(event, message)
        stamp(event.roundExecutionId, message) { startedAt = it }
    }

    override fun update(event: RoundExecutionStartRetryStartedEvent, message: EventMessage) {
        reports.execution(
            message, event.organizationId, event.trainingJobId, event.roundId, event.roundNumber,
            event.runtimeId, event.executionPlanId, event.roundExecutionId, "StartRetryStarted",
            event.runtimeEngineJobId, null,
        )
        super.update(event, message)
        stamp(event.roundExecutionId, message) { startedAt = it }
    }

    override fun update(event: RoundExecutionRuntimeRetryStartedEvent, message: EventMessage) {
        reports.execution(
            message, event.organizationId, event.trainingJobId, event.roundId, event.roundNumber,
            event.runtimeId, event.executionPlanId, event.roundExecutionId, "RuntimeRetryStarted",
            event.runtimeEngineJobId, null,
        )
        super.update(event, message)
        stamp(event.roundExecutionId, message) { startedAt = it }
    }

    override fun update(event: AgentLocalModelUpdateSubmittedEvent, message: EventMessage) {
        super.update(event, message)
        stamp(event.roundExecutionId, message) { submittedAt = it }
    }

    override fun update(event: RoundExecutionStartFailedEvent, message: EventMessage) {
        super.update(event, message)
        reports.execution(
            message, event.organizationId, event.trainingJobId, event.roundId, event.roundNumber,
            event.runtimeId, event.executionPlanId, event.roundExecutionId, "StartFailed",
            event.runtimeEngineJobId, event.failureReason,
        )
    }

    override fun update(event: RoundExecutionStartRetryFailedEvent, message: EventMessage) {
        super.update(event, message)
        reports.execution(
            message, event.organizationId, event.trainingJobId, event.roundId, event.roundNumber,
            event.runtimeId, event.executionPlanId, event.roundExecutionId, "StartRetryFailed",
            event.runtimeEngineJobId, event.failureReason,
        )
    }

    override fun update(event: RoundExecutionCompletedEvent, message: EventMessage) {
        super.update(event, message)
        reports.execution(
            message, event.organizationId, event.trainingJobId, event.roundId, event.roundNumber,
            event.runtimeId, event.executionPlanId, event.roundExecutionId, "Completed",
            event.runtimeEngineJobId, null,
        )
    }

    override fun update(event: RoundExecutionFailedEvent, message: EventMessage) {
        super.update(event, message)
        reports.execution(
            message, event.organizationId, event.trainingJobId, event.roundId, event.roundNumber,
            event.runtimeId, event.executionPlanId, event.roundExecutionId, "Failed",
            event.runtimeEngineJobId, event.failureReason,
        )
    }

    override fun update(event: RoundExecutionRuntimeRetryFailedEvent, message: EventMessage) {
        super.update(event, message)
        reports.execution(
            message, event.organizationId, event.trainingJobId, event.roundId, event.roundNumber,
            event.runtimeId, event.executionPlanId, event.roundExecutionId, "RuntimeRetryFailed",
            event.runtimeEngineJobId, event.failureReason,
        )
    }

    private fun stamp(
        id: UUID,
        message: EventMessage,
        setTime: RoundExecutionCatalogReadModelProjection.(LocalDateTime) -> Unit,
    ) {
        val row = checkNotNull(catalog.findProjectionById(id))
        row.setTime(LocalDateTime.ofInstant(message.timestamp(), ZoneOffset.UTC))
        catalog.save(row)
    }

    // Cleanup can finish after another attempt starts. Never rewind the execution state.
    private fun released(id: UUID, jobId: String?, reason: String?, message: EventMessage) {
        val row = catalog.findProjectionById(id) ?: return
        if (row.runtimeEngineJobId != jobId) return
        row.runtimeEngineReleaseFailureReason = reason
        ProjectionMetadata.assign(row, message)
        catalog.save(row)
    }

    override fun update(event: RuntimeEngineJobReleaseFailedOrSkippedEvent, message: EventMessage) =
        released(event.roundExecutionId, event.runtimeEngineJobId, event.runtimeEngineReleaseFailureReason, message)

    override fun update(event: RuntimeEngineJobReleaseFailedOrSkippedAfterStartFailureEvent, message: EventMessage) =
        released(event.roundExecutionId, event.runtimeEngineJobId, event.runtimeEngineReleaseFailureReason, message)

    override fun update(event: RuntimeEngineJobReleaseFailedOrSkippedAfterRetryEvent, message: EventMessage) =
        released(event.roundExecutionId, event.runtimeEngineJobId, event.runtimeEngineReleaseFailureReason, message)

    override fun update(event: RuntimeEngineJobReleaseFailedOrSkippedAfterRuntimeRetryEvent, message: EventMessage) =
        released(event.roundExecutionId, event.runtimeEngineJobId, event.runtimeEngineReleaseFailureReason, message)
}

@Component
class RoundRetryAdapter(
    private val plans: AcceptedRoundPlans,
    private val starters: List<RoundStarter>,
    mapper: ObjectMapper,
) : RetryRoundExecutionAfterStartFailureService, RetryRoundExecutionAfterRuntimeFailureService {
    private val reader = mapper.readerFor(StartRoundExecutionInput::class.java)
        .without(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)

    private fun retry(id: UUID, matches: (StartRoundExecutionInput) -> Boolean): StartRoundExecutionResult {
        val plan = plans.findById(id).orElse(null)
            ?: return StartRoundExecutionResult.Unavailable("Accepted execution plan $id is not projected.")
        val request = reader.readValue<StartRoundExecutionInput>(plan.payload)
        if (request.executionPlanId != id || !matches(request)) {
            return StartRoundExecutionResult.Rejected(null, "Retry does not match accepted execution plan $id.")
        }
        val starter = starters.singleOrNull { it.supports(request) }
            ?: return StartRoundExecutionResult.Unavailable("Expected one runtime engine for execution plan $id.")
        return starter.start(request, "round-${request.roundNumber}-${UUID.randomUUID()}")
    }

    override fun execute(input: RetryRoundExecutionAfterStartFailureInput): RetryRoundExecutionAfterStartFailureResult {
        val result = retry(input.executionPlanId) {
            it.roundExecutionId == input.roundExecutionId && it.executionSessionId == input.executionSessionId &&
                it.trainingJobId == input.trainingJobId && it.trainingRunConfigurationId == input.trainingRunConfigurationId &&
                it.roundId == input.roundId && it.roundNumber == input.roundNumber && it.runtimeId == input.runtimeId &&
                it.datasetId == input.datasetId && it.organizationId == input.organizationId &&
                it.featureSchemaId == input.featureSchemaId && it.baseModelId == input.baseModelId
        }
        return when (result) {
            is StartRoundExecutionResult.Succeeded -> RetryRoundExecutionAfterStartFailureResult.Succeeded(result.runtimeEngineJobId)
            is StartRoundExecutionResult.Rejected -> RetryRoundExecutionAfterStartFailureResult.Rejected(
                result.runtimeEngineJobId, result.failureReason,
            )
            is StartRoundExecutionResult.Unavailable -> RetryRoundExecutionAfterStartFailureResult.Unavailable(result.failureReason)
        }
    }

    override fun execute(input: RetryRoundExecutionAfterRuntimeFailureInput): RetryRoundExecutionAfterRuntimeFailureResult {
        val result = retry(input.executionPlanId) {
            it.roundExecutionId == input.roundExecutionId && it.executionSessionId == input.executionSessionId &&
                it.trainingJobId == input.trainingJobId && it.trainingRunConfigurationId == input.trainingRunConfigurationId &&
                it.roundId == input.roundId && it.roundNumber == input.roundNumber && it.runtimeId == input.runtimeId &&
                it.datasetId == input.datasetId && it.organizationId == input.organizationId &&
                it.featureSchemaId == input.featureSchemaId && it.baseModelId == input.baseModelId
        }
        return when (result) {
            is StartRoundExecutionResult.Succeeded -> RetryRoundExecutionAfterRuntimeFailureResult.Succeeded(result.runtimeEngineJobId)
            is StartRoundExecutionResult.Rejected -> RetryRoundExecutionAfterRuntimeFailureResult.Rejected(
                result.runtimeEngineJobId, result.failureReason,
            )
            is StartRoundExecutionResult.Unavailable -> RetryRoundExecutionAfterRuntimeFailureResult.Unavailable(result.failureReason)
        }
    }
}
