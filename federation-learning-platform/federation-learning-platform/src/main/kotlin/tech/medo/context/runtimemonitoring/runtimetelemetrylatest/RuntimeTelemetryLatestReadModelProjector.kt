package tech.medo.runtimemonitoring.runtimetelemetrylatest

import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.axonframework.messaging.eventhandling.EventMessage
import org.axonframework.messaging.core.annotation.Namespace
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.shared.application.metadata.ProjectionMetadata


import tech.medo.runtimemonitoring.events.RuntimeTelemetryRecordedEvent



interface RuntimeTelemetryLatestReadModelProjectionUpdater {
    fun update(
        event: RuntimeTelemetryRecordedEvent,
        message: EventMessage
    )
}

open class DefaultRuntimeTelemetryLatestReadModelProjectionUpdater(
    private val repository: RuntimeTelemetryLatestReadModelRepository
) : RuntimeTelemetryLatestReadModelProjectionUpdater {
    @Transactional
    open override fun update(
        event: RuntimeTelemetryRecordedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.nodeId) ?: RuntimeTelemetryLatestReadModelProjection().apply {
                this.nodeId = event.nodeId
        }
            entity.nodeId = event.nodeId
            entity.runtimeAgentId = event.runtimeAgentId
            event.federationId?.let { entity.federationId = it }
            event.federationName?.let { entity.federationName = it }
            event.trainingJobId?.let { entity.trainingJobId = it }
            event.trainingJobObjective?.let { entity.trainingJobObjective = it }
            event.roundExecutionId?.let { entity.roundExecutionId = it }
            event.runtimeNodeName?.let { entity.runtimeNodeName = it }
            event.cpuLoad?.let { entity.cpuLoad = it }
            event.gpuLoad?.let { entity.gpuLoad = it }
            event.memoryLoad?.let { entity.memoryLoad = it }
            event.lastHeartbeatAt?.let { entity.lastHeartbeatAt = it }
            event.lastRecoveredAt?.let { entity.lastRecoveredAt = it }
            entity.offlineDetectionPending = event.offlineDetectionPending
            entity.recoveryDetectionPending = event.recoveryDetectionPending
            entity.resourcePressureDetectionPending = event.resourcePressureDetectionPending
            event.offlineReason?.let { entity.offlineReason = it }
            event.recoveryReason?.let { entity.recoveryReason = it }
            event.pressureType?.let { entity.pressureType = it }
            event.observedValue?.let { entity.observedValue = it }
            event.thresholdValue?.let { entity.thresholdValue = it }
            event.alertSeverity?.let { entity.alertSeverity = it }
            event.alertMessage?.let { entity.alertMessage = it }
            entity.healthStatus = event.healthStatus
            entity.telemetryRetentionPolicy = event.telemetryRetentionPolicy
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

}

@Configuration(proxyBeanMethods = false)
class RuntimeTelemetryLatestReadModelProjectionUpdaterConfiguration {
    @Bean
    @ConditionalOnMissingBean(RuntimeTelemetryLatestReadModelProjectionUpdater::class)
    fun defaultRuntimeTelemetryLatestReadModelProjectionUpdater(
        repository: RuntimeTelemetryLatestReadModelRepository
    ): RuntimeTelemetryLatestReadModelProjectionUpdater =
        DefaultRuntimeTelemetryLatestReadModelProjectionUpdater(repository)
}

@Namespace("readmodel-runtime-telemetry-latest")
@Component
class RuntimeTelemetryLatestReadModelProjector(
    private val updater: RuntimeTelemetryLatestReadModelProjectionUpdater
) {
    @EventHandler
    fun on(
        event: RuntimeTelemetryRecordedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }
}
