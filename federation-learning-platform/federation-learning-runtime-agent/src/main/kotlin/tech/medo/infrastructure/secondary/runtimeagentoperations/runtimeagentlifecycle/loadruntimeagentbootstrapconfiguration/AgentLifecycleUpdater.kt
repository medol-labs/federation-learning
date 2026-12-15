package tech.medo.infrastructure.secondary.runtimeagentoperations.runtimeagentlifecycle.loadruntimeagentbootstrapconfiguration

import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.UUID
import org.axonframework.messaging.eventhandling.EventMessage
import org.springframework.context.annotation.Primary
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import org.slf4j.LoggerFactory
import tech.medo.runtimeagentoperations.events.*
import tech.medo.runtimeagentoperations.runtimeagentlifecyclecatalog.*
import tech.medo.shared.application.metadata.ProjectionMetadata

@Component
@Primary
@Transactional
class AgentLifecycleUpdater(
    private val rows: RuntimeAgentLifecycleCatalogReadModelRepository,
) : DefaultRuntimeAgentLifecycleCatalogReadModelProjectionUpdater(rows) {
    override fun update(event: RuntimeAgentBootstrapConfigurationLoadFailedEvent, message: EventMessage) {
        val id = event.failedRuntimeAgentId
        if (id == null) {
            LoggerFactory.getLogger(javaClass).warn("Bootstrap {} has no valid agent ID: {}", event.bootstrapRequestId, event.failureReason)
            return
        }
        val row = rows.findProjectionById(id) ?: RuntimeAgentLifecycleCatalogReadModelProjection()
        row.runtimeAgentId = id
        row.lifecycleStatus = "BootstrapFailed"
        row.bootstrapConfigurationLoaded = false
        row.bootstrapFailedAt = LocalDateTime.ofInstant(message.timestamp(), ZoneOffset.UTC)
        row.bootstrapFailureReason = event.failureReason
        ProjectionMetadata.assign(row, message)
        rows.save(row)
    }

    override fun update(event: RuntimeAgentBootstrapConfigurationLoadedEvent, message: EventMessage) {
        super.update(event, message)
        change(event.runtimeAgentId) {
            lifecycleStatus = "BootstrapLoaded"
            bootstrappedAt = LocalDateTime.ofInstant(message.timestamp(), ZoneOffset.UTC)
            bootstrapFailureReason = null
            bootstrapFailedAt = null
        }
    }

    override fun update(event: RuntimeAgentStartedEvent, message: EventMessage) {
        super.update(event, message)
        change(event.runtimeAgentId) { lifecycleStatus = "Started" }
    }

    override fun update(event: RuntimeInstanceSelfCheckPassedEvent, message: EventMessage) {
        super.update(event, message)
        change(event.runtimeAgentId) { lifecycleStatus = if (event.runtimeAgentSelfCheckPassed) "Ready" else "SelfCheckFailed" }
    }

    private fun change(id: UUID, apply: RuntimeAgentLifecycleCatalogReadModelProjection.() -> Unit) {
        val row = checkNotNull(rows.findProjectionById(id))
        row.apply()
        rows.save(row)
    }
}
