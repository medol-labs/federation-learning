package tech.medo.dataexchange.dataexportjob

import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.axonframework.messaging.eventhandling.EventMessage
import org.axonframework.messaging.core.annotation.Namespace
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.shared.application.metadata.ProjectionMetadata
import tech.medo.shared.application.metadata.MetadataKeys


import tech.medo.dataexchange.events.DataExportRequestedEvent
import tech.medo.dataexchange.events.DataExportProcessingStartedEvent
import tech.medo.dataexchange.events.DataExportCompletedEvent
import tech.medo.dataexchange.events.DataExportFailedEvent
import tech.medo.dataexchange.domain.states.DataExportJobStateEnum
import java.time.LocalDateTime
import java.time.ZoneOffset


interface DataExportJobCatalogReadModelProjectionUpdater {
    fun update(
        event: DataExportRequestedEvent,
        message: EventMessage
    )

    fun update(
        event: DataExportProcessingStartedEvent,
        message: EventMessage
    )

    fun update(
        event: DataExportCompletedEvent,
        message: EventMessage
    )

    fun update(
        event: DataExportFailedEvent,
        message: EventMessage
    )
}

open class DefaultDataExportJobCatalogReadModelProjectionUpdater(
    private val repository: DataExportJobCatalogReadModelRepository
) : DataExportJobCatalogReadModelProjectionUpdater {
    @Transactional
    open override fun update(
        event: DataExportRequestedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.dataExportJobId) ?: DataExportJobCatalogReadModelProjection().apply {
                this.dataExportJobId = event.dataExportJobId
        }
            entity.dataExportJobId = event.dataExportJobId
            entity.resourceName = event.resourceName
            entity.criteriaJson = event.criteriaJson
            entity.sortJson = event.sortJson
            entity.columnsJson = event.columnsJson
            event.requestedLocale?.let { entity.requestedLocale = it }
            entity.requestedAt = event.requestedAt
            entity.snapshotUpperBound = event.snapshotUpperBound
            entity.requestHash = event.requestHash
            entity.status = event.status
            entity.fileName = event.fileName
            entity.state = DataExportJobStateEnum.Requested
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: DataExportProcessingStartedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.dataExportJobId) ?: DataExportJobCatalogReadModelProjection().apply {
                this.dataExportJobId = event.dataExportJobId
        }
            entity.dataExportJobId = event.dataExportJobId
            entity.status = event.status
            entity.state = DataExportJobStateEnum.Processing
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: DataExportCompletedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.dataExportJobId) ?: DataExportJobCatalogReadModelProjection().apply {
                this.dataExportJobId = event.dataExportJobId
        }
            entity.dataExportJobId = event.dataExportJobId
            entity.status = event.status
            entity.fileName = event.fileName
            entity.filePath = event.filePath
            entity.downloadUri = event.downloadUri
            entity.rowCount = event.rowCount
            entity.state = DataExportJobStateEnum.Completed
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: DataExportFailedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.dataExportJobId) ?: DataExportJobCatalogReadModelProjection().apply {
                this.dataExportJobId = event.dataExportJobId
        }
            entity.dataExportJobId = event.dataExportJobId
            entity.status = event.status
            entity.errorMessage = event.errorMessage
            entity.state = DataExportJobStateEnum.Failed
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    private fun eventTime(message: EventMessage): LocalDateTime =
        LocalDateTime.ofInstant(message.timestamp(), ZoneOffset.UTC)

}

@Configuration(proxyBeanMethods = false)
class DataExportJobCatalogReadModelProjectionUpdaterConfiguration {
    @Bean
    @ConditionalOnMissingBean(DataExportJobCatalogReadModelProjectionUpdater::class)
    fun defaultDataExportJobCatalogReadModelProjectionUpdater(
        repository: DataExportJobCatalogReadModelRepository
    ): DataExportJobCatalogReadModelProjectionUpdater =
        DefaultDataExportJobCatalogReadModelProjectionUpdater(repository)
}

@Namespace("readmodel-federation-learning-support-data-export-job-catalog")
@Component
class DataExportJobCatalogReadModelProjector(
    private val updater: DataExportJobCatalogReadModelProjectionUpdater
) {
    private fun accepts(message: EventMessage): Boolean =
        message.metadata()[MetadataKeys.DEPLOYMENT_NAME]?.toString() == "federation-learning-support"

    @EventHandler
    fun on(
        event: DataExportRequestedEvent,
        message: EventMessage
    ) {
        if (!accepts(message)) return
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: DataExportProcessingStartedEvent,
        message: EventMessage
    ) {
        if (!accepts(message)) return
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: DataExportCompletedEvent,
        message: EventMessage
    ) {
        if (!accepts(message)) return
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: DataExportFailedEvent,
        message: EventMessage
    ) {
        if (!accepts(message)) return
        updater.update(event, message)
    }
}
