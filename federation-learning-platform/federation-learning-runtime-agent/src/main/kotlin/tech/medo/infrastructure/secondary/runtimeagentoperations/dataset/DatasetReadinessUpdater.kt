package tech.medo.infrastructure.secondary.runtimeagentoperations.dataset

import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.UUID
import org.axonframework.messaging.eventhandling.EventMessage
import org.springframework.context.annotation.Primary
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.runtimeagentoperations.datasetreadiness.*
import tech.medo.runtimeagentoperations.events.*

@Component
@Primary
@Transactional
class DatasetReadinessUpdater(
    private val reports: tech.medo.infrastructure.secondary.runtimeagentoperations.reporting.PlatformReports,
    private val rows: DatasetReadinessReadModelRepository,
) : DefaultDatasetReadinessReadModelProjectionUpdater(rows) {
    override fun update(event: DatasetDeclaredEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.datasetId, message)
    }

    override fun update(event: DatasetApprovedForTrainingEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.datasetId, message) { approvalStatus = "Approved" }
        reports.approval(message, checkNotNull(rows.findProjectionById(event.datasetId)?.organizationId), event.datasetId, "Approved")
    }

    override fun update(event: DatasetRejectedForTrainingEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.datasetId, message) { approvalStatus = "Rejected" }
        reports.approval(message, checkNotNull(rows.findProjectionById(event.datasetId)?.organizationId), event.datasetId, "Rejected")
    }

    override fun update(event: DatasetTrainingApprovalRevokedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.datasetId, message) { approvalStatus = "ApprovalRevoked" }
        reports.approval(message, checkNotNull(rows.findProjectionById(event.datasetId)?.organizationId), event.datasetId, "ApprovalRevoked")
    }

    override fun update(event: AgentDatasetAccessValidatedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.datasetId, message) { lastAccessValidatedAt = lastUpdatedAt }
    }

    override fun update(event: AgentDatasetAccessRevalidatedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.datasetId, message) { lastAccessValidatedAt = lastUpdatedAt }
    }

    override fun update(event: AgentDatasetAccessValidationFailedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.datasetId, message) { lastAccessValidatedAt = lastUpdatedAt }
    }

    override fun update(event: AgentDatasetAccessRevalidationFailedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.datasetId, message) { lastAccessValidatedAt = lastUpdatedAt }
    }

    override fun update(event: AgentDatasetMetadataReportedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.datasetId, message) { lastProfiledAt = lastUpdatedAt; contractStatus = "Pending" }
    }

    override fun update(event: AgentDatasetReprofiledEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.datasetId, message) { lastProfiledAt = lastUpdatedAt; contractStatus = "Pending" }
    }

    override fun update(event: AgentDatasetProfilingFailedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.datasetId, message)
    }

    override fun update(event: AgentDatasetReprofilingFailedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.datasetId, message)
    }

    override fun update(event: DatasetContractValidatedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.datasetId, message)
    }

    override fun update(event: DatasetContractRevalidatedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.datasetId, message)
    }

    override fun update(event: DatasetContractValidationFailedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.datasetId, message)
    }

    override fun update(event: DatasetContractRevalidationFailedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.datasetId, message)
    }

    private fun refresh(
        id: UUID,
        message: EventMessage,
        applyOutcome: DatasetReadinessReadModelProjection.() -> Unit = {},
    ) {
        val row = checkNotNull(rows.findProjectionById(id))
        row.lastUpdatedAt = LocalDateTime.ofInstant(message.timestamp(), ZoneOffset.UTC)
        row.applyOutcome()
        row.evaluateReadiness()
        rows.save(row)
    }
}

internal fun DatasetReadinessReadModelProjection.evaluateReadiness() {
    val checks = linkedMapOf(
        "DatasetAccess" to (accessStatus == "Checked" && readable == true && schemaReadable == true && sampleBatchReadable == true),
        "DatasetProfile" to (metadataStatus == "Reported" && (sampleCount ?: 0) > 0),
        "DatasetContract" to (contractStatus == "ContractValidationCompleted" && schemaCompatible == true && labelCompatible == true),
        "TrainingApproval" to (approvalStatus == "Approved"),
    )
    missingRequirements = checks.filterValues { !it }.keys.toList()
    blockingReasons = buildList {
        if ("DatasetAccess" in missingRequirements) add("Dataset access not validated")
        if ("DatasetProfile" in missingRequirements) add("No successful non-empty profile")
        if ("DatasetContract" in missingRequirements) add("Dataset contract not satisfied")
        if ("TrainingApproval" in missingRequirements) add("Training approval: ${approvalStatus ?: "Pending"}")
    }
    readinessScore = checks.values.count { it } * 100 / checks.size
    readyForTraining = missingRequirements.isEmpty()
    // Local readiness does not establish that the platform sees an active runtime.
    canBeSelectedForTraining = when {
        readyForTraining != true || runtimeId == null -> false
        runtimeStatus == null -> null
        else -> runtimeStatus in setOf("Connected", "Active", "Online", "Recovered")
    }
    overallReadiness = if (readyForTraining == true) "Ready" else "Blocked"
}
