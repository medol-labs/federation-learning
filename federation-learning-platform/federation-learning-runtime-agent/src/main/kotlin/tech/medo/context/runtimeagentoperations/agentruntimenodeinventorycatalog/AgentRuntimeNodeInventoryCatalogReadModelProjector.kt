package tech.medo.runtimeagentoperations.agentruntimenodeinventorycatalog

import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.axonframework.messaging.eventhandling.EventMessage
import org.axonframework.messaging.core.annotation.Namespace
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.shared.application.metadata.ProjectionMetadata


import tech.medo.runtimeagentoperations.events.AgentRuntimeNodeInventoryReportedEvent



interface AgentRuntimeNodeInventoryCatalogReadModelProjectionUpdater {
    fun update(
        event: AgentRuntimeNodeInventoryReportedEvent,
        message: EventMessage
    )
}

open class DefaultAgentRuntimeNodeInventoryCatalogReadModelProjectionUpdater(
    private val repository: AgentRuntimeNodeInventoryCatalogReadModelRepository
) : AgentRuntimeNodeInventoryCatalogReadModelProjectionUpdater {
    @Transactional
    open override fun update(
        event: AgentRuntimeNodeInventoryReportedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.runtimeNodeInventoryReportId) ?: AgentRuntimeNodeInventoryCatalogReadModelProjection().apply {
                this.runtimeNodeInventoryReportId = event.runtimeNodeInventoryReportId
        }
            entity.nodeId = event.nodeId
            entity.runtimeNodeInventoryReportId = event.runtimeNodeInventoryReportId
            entity.organizationId = event.organizationId
            entity.runtimeInfrastructureId = event.runtimeInfrastructureId
            entity.runtimeAgentId = event.runtimeAgentId
            event.organizationName?.let { entity.organizationName = it }
            entity.runtimeNodeName = event.runtimeNodeName
            event.infrastructureNodeId?.let { entity.infrastructureNodeId = it }
            entity.runtimeNodeRole = event.runtimeNodeRole
            entity.nodeReady = event.nodeReady
            event.runtimeEngineVersion?.let { entity.runtimeEngineVersion = it }
            event.containerEngineVersion?.let { entity.containerEngineVersion = it }
            event.operatingSystem?.let { entity.operatingSystem = it }
            entity.architecture = event.architecture
            entity.inventoryHash = event.inventoryHash
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

}

@Configuration(proxyBeanMethods = false)
class AgentRuntimeNodeInventoryCatalogReadModelProjectionUpdaterConfiguration {
    @Bean
    @ConditionalOnMissingBean(AgentRuntimeNodeInventoryCatalogReadModelProjectionUpdater::class)
    fun defaultAgentRuntimeNodeInventoryCatalogReadModelProjectionUpdater(
        repository: AgentRuntimeNodeInventoryCatalogReadModelRepository
    ): AgentRuntimeNodeInventoryCatalogReadModelProjectionUpdater =
        DefaultAgentRuntimeNodeInventoryCatalogReadModelProjectionUpdater(repository)
}

@Namespace("readmodel-agent-runtime-node-inventory-catalog")
@Component
class AgentRuntimeNodeInventoryCatalogReadModelProjector(
    private val updater: AgentRuntimeNodeInventoryCatalogReadModelProjectionUpdater
) {
    @EventHandler
    fun on(
        event: AgentRuntimeNodeInventoryReportedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }
}
