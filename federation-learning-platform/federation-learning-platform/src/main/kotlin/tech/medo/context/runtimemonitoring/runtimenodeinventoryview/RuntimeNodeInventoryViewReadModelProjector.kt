package tech.medo.runtimemonitoring.runtimenodeinventoryview

import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.axonframework.messaging.eventhandling.EventMessage
import org.axonframework.messaging.core.annotation.Namespace
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.shared.application.metadata.ProjectionMetadata


import tech.medo.runtimemonitoring.events.RuntimeNodeInventoryReportedEvent



interface RuntimeNodeInventoryViewReadModelProjectionUpdater {
    fun update(
        event: RuntimeNodeInventoryReportedEvent,
        message: EventMessage
    )
}

open class DefaultRuntimeNodeInventoryViewReadModelProjectionUpdater(
    private val repository: RuntimeNodeInventoryViewReadModelRepository
) : RuntimeNodeInventoryViewReadModelProjectionUpdater {
    @Transactional
    open override fun update(
        event: RuntimeNodeInventoryReportedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.nodeId) ?: RuntimeNodeInventoryViewReadModelProjection().apply {
                this.nodeId = event.nodeId
        }
            entity.nodeId = event.nodeId
            entity.runtimeNodeInventoryReportId = event.runtimeNodeInventoryReportId
            entity.organizationId = event.organizationId
            entity.runtimeInfrastructureId = event.runtimeInfrastructureId
            entity.runtimeAgentId = event.runtimeAgentId
            event.organizationName?.let { entity.organizationName = it }
            event.runtimeName?.let { entity.runtimeName = it }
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
class RuntimeNodeInventoryViewReadModelProjectionUpdaterConfiguration {
    @Bean
    @ConditionalOnMissingBean(RuntimeNodeInventoryViewReadModelProjectionUpdater::class)
    fun defaultRuntimeNodeInventoryViewReadModelProjectionUpdater(
        repository: RuntimeNodeInventoryViewReadModelRepository
    ): RuntimeNodeInventoryViewReadModelProjectionUpdater =
        DefaultRuntimeNodeInventoryViewReadModelProjectionUpdater(repository)
}

@Namespace("readmodel-runtime-node-inventory-view")
@Component
class RuntimeNodeInventoryViewReadModelProjector(
    private val updater: RuntimeNodeInventoryViewReadModelProjectionUpdater
) {
    @EventHandler
    fun on(
        event: RuntimeNodeInventoryReportedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }
}
