package tech.medo.infrastructure.secondary.runtimeprovisioning.runtimeagentendpointcatalog

import java.util.UUID
import org.axonframework.messaging.eventhandling.EventMessage
import org.springframework.context.annotation.Primary
import org.springframework.data.jpa.domain.Specification
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.runtimegovernance.events.RuntimeIdentityActivatedEvent
import tech.medo.runtimegovernance.events.RuntimeIdentityRevokedEvent
import tech.medo.runtimemonitoring.events.RuntimeAgentOfflineDetectedEvent
import tech.medo.runtimemonitoring.events.RuntimeAgentRecoveredEvent
import tech.medo.runtimeprovisioning.events.RuntimeConnectionEstablishedEvent
import tech.medo.runtimeprovisioning.infrastructure.secondary.persistence.runtimeagentendpointcatalogreadmodel.RuntimeAgentEndpointCatalogReadModelEntity
import tech.medo.runtimeprovisioning.infrastructure.secondary.persistence.runtimeagentendpointcatalogreadmodel.SpringDataRuntimeAgentEndpointCatalogReadModelRepository
import tech.medo.runtimeprovisioning.runtimeagentendpointcatalog.DefaultRuntimeAgentEndpointCatalogReadModelProjectionUpdater
import tech.medo.runtimeprovisioning.runtimeagentendpointcatalog.RuntimeAgentEndpointCatalogReadModelRepository
import tech.medo.shared.application.metadata.ProjectionMetadata

@Component
@Primary
@Transactional
class EndpointStatusProjectionUpdater(
    repository: RuntimeAgentEndpointCatalogReadModelRepository,
    private val endpoints: SpringDataRuntimeAgentEndpointCatalogReadModelRepository,
) : DefaultRuntimeAgentEndpointCatalogReadModelProjectionUpdater(repository) {
    override fun update(event: RuntimeIdentityRevokedEvent, message: EventMessage) {
        val matching = Specification<RuntimeAgentEndpointCatalogReadModelEntity> { root, _, cb ->
            cb.equal(root.get<UUID>("runtimeId"), event.runtimeId)
        }
        endpoints.findAll(matching).forEach { row ->
            row.connectionStatus = "Revoked"
            ProjectionMetadata.assign(row, message)
        }
    }

    override fun update(event: RuntimeConnectionEstablishedEvent, message: EventMessage) {
        val existing = endpoints.findById(event.runtimeAgentId).orElse(null)
        if (existing?.connectionStatus != "Revoked") super.update(event, message)
    }

    override fun update(event: RuntimeIdentityActivatedEvent, message: EventMessage) {
        val existing = endpoints.findById(event.runtimeAgentId).orElse(null)
        if (existing?.connectionStatus == "Revoked" && existing.runtimeId != event.runtimeId) {
            existing.connectionStatus = "Connected"
        }
        super.update(event, message)
    }

    override fun update(event: RuntimeAgentOfflineDetectedEvent, message: EventMessage) =
        changeConnection(event.runtimeAgentId, "Offline", message)

    override fun update(event: RuntimeAgentRecoveredEvent, message: EventMessage) =
        changeConnection(event.runtimeAgentId, "Connected", message)

    private fun changeConnection(agentId: UUID, status: String, message: EventMessage) {
        val row = endpoints.findById(agentId).orElse(null) ?: return
        if (row.connectionStatus == "Revoked") return
        row.connectionStatus = status
        ProjectionMetadata.assign(row, message)
    }
}
