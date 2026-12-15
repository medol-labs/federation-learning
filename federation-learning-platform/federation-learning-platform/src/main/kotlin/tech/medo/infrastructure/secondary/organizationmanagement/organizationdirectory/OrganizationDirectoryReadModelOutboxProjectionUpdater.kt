package tech.medo.infrastructure.secondary.organizationmanagement.organizationdirectory

import org.axonframework.messaging.eventhandling.EventMessage
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.organizationmanagement.domain.states.OrganizationStateEnum
import tech.medo.organizationmanagement.events.OrganizationActivatedEvent
import tech.medo.organizationmanagement.events.OrganizationDeactivatedEvent
import tech.medo.organizationmanagement.events.OrganizationReactivatedEvent
import tech.medo.organizationmanagement.events.OrganizationRegisteredEvent
import tech.medo.organizationmanagement.organizationdirectory.OrganizationDirectoryReadModelProjection
import tech.medo.organizationmanagement.organizationdirectory.OrganizationDirectoryReadModelProjectionUpdater
import tech.medo.organizationmanagement.organizationdirectory.OrganizationDirectoryReadModelRepository
import tech.medo.organizationmanagement.organizationdirectory.toReadModel
import tech.medo.shared.application.metadata.ProjectionMetadata
import tech.medo.shared.application.outbox.MedolOutboxAppender

@Component
class OrganizationDirectoryReadModelOutboxProjectionUpdater(
    private val repository: OrganizationDirectoryReadModelRepository,
    private val approvals: DatasetApprovals,
    private val outbox: MedolOutboxAppender
) : OrganizationDirectoryReadModelProjectionUpdater {
    @Transactional
    override fun update(
        event: OrganizationRegisteredEvent,
        message: EventMessage
    ) {
        val entity = repository.findProjectionById(event.organizationId) ?: OrganizationDirectoryReadModelProjection().apply {
            organizationId = event.organizationId
        }
        entity.organizationId = event.organizationId
        entity.organizationName = event.organizationName
        entity.organizationType = event.organizationType
        entity.state = OrganizationStateEnum.Registered
        ProjectionMetadata.assign(entity, message)
        saveAndPublish(entity, event.organizationId.toString(), message)
    }

    @Transactional
    override fun update(
        event: OrganizationActivatedEvent,
        message: EventMessage
    ) {
        val entity = repository.findProjectionById(event.organizationId) ?: OrganizationDirectoryReadModelProjection().apply {
            organizationId = event.organizationId
        }
        entity.organizationId = event.organizationId
        entity.state = OrganizationStateEnum.Active
        ProjectionMetadata.assign(entity, message)
        saveAndPublish(entity, event.organizationId.toString(), message)
    }

    @Transactional
    override fun update(
        event: OrganizationDeactivatedEvent,
        message: EventMessage
    ) {
        val entity = repository.findProjectionById(event.organizationId) ?: OrganizationDirectoryReadModelProjection().apply {
            organizationId = event.organizationId
        }
        entity.organizationId = event.organizationId
        entity.state = OrganizationStateEnum.Deactivated
        ProjectionMetadata.assign(entity, message)
        saveAndPublish(entity, event.organizationId.toString(), message)
    }

    @Transactional
    override fun update(
        event: OrganizationReactivatedEvent,
        message: EventMessage
    ) {
        val entity = repository.findProjectionById(event.organizationId) ?: OrganizationDirectoryReadModelProjection().apply {
            organizationId = event.organizationId
        }
        entity.organizationId = event.organizationId
        entity.state = OrganizationStateEnum.Active
        ProjectionMetadata.assign(entity, message)
        saveAndPublish(entity, event.organizationId.toString(), message)
    }

    @Transactional
    override fun update(event: tech.medo.datasetgovernance.events.RuntimeDatasetApprovalRecordedEvent, message: EventMessage) {
        approvals.record(event)
        val row = repository.findProjectionById(event.organizationId) ?: return
        row.approvedDatasetCount = approvals.countByOrganizationIdAndApprovalStatus(event.organizationId, "Approved")
        ProjectionMetadata.assign(row, message)
        saveAndPublish(row, event.organizationId.toString(), message)
    }

    private fun saveAndPublish(
        entity: OrganizationDirectoryReadModelProjection,
        readModelKey: String,
        message: EventMessage
    ) {
        repository.save(entity)
        outbox.appendReadModel(
            sourceContext = "OrganizationManagement",
            sourceReadModel = "OrganizationDirectory",
            readModelKey = readModelKey,
            operation = "UPSERT",
            payload = entity.toReadModel(),
            message = message
        )
    }
}
