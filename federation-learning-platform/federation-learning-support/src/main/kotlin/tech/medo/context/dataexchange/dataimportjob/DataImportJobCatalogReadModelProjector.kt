package tech.medo.dataexchange.dataimportjob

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


import tech.medo.dataexchange.events.DataImportRequestedEvent
import tech.medo.dataexchange.events.DataImportProcessingStartedEvent
import tech.medo.dataexchange.events.DataImportCompletedEvent
import tech.medo.dataexchange.events.DataImportFailedEvent
import tech.medo.dataexchange.domain.states.DataImportJobStateEnum
import java.time.LocalDateTime
import java.time.ZoneOffset


interface DataImportJobCatalogReadModelProjectionUpdater {
    fun update(
        event: DataImportRequestedEvent,
        message: EventMessage
    )

    fun update(
        event: DataImportProcessingStartedEvent,
        message: EventMessage
    )

    fun update(
        event: DataImportCompletedEvent,
        message: EventMessage
    )

    fun update(
        event: DataImportFailedEvent,
        message: EventMessage
    )
}

open class DefaultDataImportJobCatalogReadModelProjectionUpdater(
    private val repository: DataImportJobCatalogReadModelRepository
) : DataImportJobCatalogReadModelProjectionUpdater {
    @Transactional
    open override fun update(
        event: DataImportRequestedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.dataImportJobId) ?: DataImportJobCatalogReadModelProjection().apply {
                this.dataImportJobId = event.dataImportJobId
        }
            entity.dataImportJobId = event.dataImportJobId
            entity.commandName = event.commandName
            entity.resourceName = event.resourceName
            entity.originalFileName = event.originalFileName
            entity.filePath = event.filePath
            event.requestedLocale?.let { entity.requestedLocale = it }
            entity.requestedAt = event.requestedAt
            entity.requestHash = event.requestHash
            entity.status = event.status
            entity.state = DataImportJobStateEnum.Requested
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: DataImportProcessingStartedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.dataImportJobId) ?: DataImportJobCatalogReadModelProjection().apply {
                this.dataImportJobId = event.dataImportJobId
        }
            entity.dataImportJobId = event.dataImportJobId
            entity.status = event.status
            entity.totalRows = event.totalRows
            entity.state = DataImportJobStateEnum.Processing
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: DataImportCompletedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.dataImportJobId) ?: DataImportJobCatalogReadModelProjection().apply {
                this.dataImportJobId = event.dataImportJobId
        }
            entity.dataImportJobId = event.dataImportJobId
            entity.status = event.status
            entity.totalRows = event.totalRows
            entity.successRows = event.successRows
            entity.failedRows = event.failedRows
            event.failureIndexPath?.let { entity.failureIndexPath = it }
            entity.state = DataImportJobStateEnum.Completed
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: DataImportFailedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.dataImportJobId) ?: DataImportJobCatalogReadModelProjection().apply {
                this.dataImportJobId = event.dataImportJobId
        }
            entity.dataImportJobId = event.dataImportJobId
            entity.status = event.status
            entity.errorMessage = event.errorMessage
            entity.state = DataImportJobStateEnum.Failed
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    private fun eventTime(message: EventMessage): LocalDateTime =
        LocalDateTime.ofInstant(message.timestamp(), ZoneOffset.UTC)

}

@Configuration(proxyBeanMethods = false)
class DataImportJobCatalogReadModelProjectionUpdaterConfiguration {
    @Bean
    @ConditionalOnMissingBean(DataImportJobCatalogReadModelProjectionUpdater::class)
    fun defaultDataImportJobCatalogReadModelProjectionUpdater(
        repository: DataImportJobCatalogReadModelRepository
    ): DataImportJobCatalogReadModelProjectionUpdater =
        DefaultDataImportJobCatalogReadModelProjectionUpdater(repository)
}

@Namespace("readmodel-federation-learning-support-data-import-job-catalog")
@Component
class DataImportJobCatalogReadModelProjector(
    private val updater: DataImportJobCatalogReadModelProjectionUpdater
) {
    private fun accepts(message: EventMessage): Boolean =
        message.metadata()[MetadataKeys.DEPLOYMENT_NAME]?.toString() == "federation-learning-support"

    @EventHandler
    fun on(
        event: DataImportRequestedEvent,
        message: EventMessage
    ) {
        if (!accepts(message)) return
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: DataImportProcessingStartedEvent,
        message: EventMessage
    ) {
        if (!accepts(message)) return
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: DataImportCompletedEvent,
        message: EventMessage
    ) {
        if (!accepts(message)) return
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: DataImportFailedEvent,
        message: EventMessage
    ) {
        if (!accepts(message)) return
        updater.update(event, message)
    }
}
