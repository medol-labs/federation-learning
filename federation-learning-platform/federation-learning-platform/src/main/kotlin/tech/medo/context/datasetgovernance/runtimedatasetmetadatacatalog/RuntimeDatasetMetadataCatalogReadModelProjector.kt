package tech.medo.datasetgovernance.runtimedatasetmetadatacatalog

import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.axonframework.messaging.eventhandling.EventMessage
import org.axonframework.messaging.core.annotation.Namespace
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.shared.application.metadata.ProjectionMetadata


import tech.medo.organizationmanagement.events.OrganizationRegisteredEvent
import tech.medo.datasetgovernance.events.FeatureSchemaDefinedEvent
import tech.medo.datasetgovernance.events.DatasetMetadataReportedEvent
import tech.medo.datasetgovernance.events.DatasetMetadataReprofiledEvent



interface RuntimeDatasetMetadataCatalogReadModelProjectionUpdater {
    fun update(
        event: OrganizationRegisteredEvent,
        message: EventMessage
    )

    fun update(
        event: FeatureSchemaDefinedEvent,
        message: EventMessage
    )

    fun update(
        event: DatasetMetadataReportedEvent,
        message: EventMessage
    )

    fun update(
        event: DatasetMetadataReprofiledEvent,
        message: EventMessage
    )
}

open class DefaultRuntimeDatasetMetadataCatalogReadModelProjectionUpdater(
    private val repository: RuntimeDatasetMetadataCatalogReadModelRepository
) : RuntimeDatasetMetadataCatalogReadModelProjectionUpdater {
    open override fun update(
        event: OrganizationRegisteredEvent,
        message: EventMessage
    ) {
        // Skipped: OrganizationRegisteredEvent does not provide enough key fields to locate RuntimeDatasetMetadataCatalogReadModelProjection.
    }

    open override fun update(
        event: FeatureSchemaDefinedEvent,
        message: EventMessage
    ) {
        // Skipped: FeatureSchemaDefinedEvent does not provide enough key fields to locate RuntimeDatasetMetadataCatalogReadModelProjection.
    }

    @Transactional
    open override fun update(
        event: DatasetMetadataReportedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.runtimeDatasetBindingId) ?: RuntimeDatasetMetadataCatalogReadModelProjection().apply {
                this.runtimeDatasetBindingId = event.runtimeDatasetBindingId
        }
            entity.runtimeDatasetBindingId = event.runtimeDatasetBindingId
            entity.metadataReportId = event.metadataReportId
            entity.datasetId = event.datasetId
            entity.organizationId = event.organizationId
            event.organizationName?.let { entity.organizationName = it }
            entity.runtimeId = event.runtimeId
            event.runtimeName?.let { entity.runtimeName = it }
            entity.featureSchemaId = event.featureSchemaId
            event.featureDomain?.let { entity.featureDomain = it }
            event.featureSchemaVersion?.let { entity.featureSchemaVersion = it }
            entity.datasetName = event.datasetName
            entity.sampleCount = event.sampleCount
            entity.featureCount = event.featureCount
            event.schemaCompatible?.let { entity.schemaCompatible = it }
            event.labelCompatible?.let { entity.labelCompatible = it }
            event.missingValueRate?.let { entity.missingValueRate = it }
            event.duplicateRate?.let { entity.duplicateRate = it }
            event.qualityScore?.let { entity.qualityScore = it }
            event.nonIidScore?.let { entity.nonIidScore = it }
            event.classBalanceScore?.let { entity.classBalanceScore = it }
            entity.profilingStatus = "MetadataReported"
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: DatasetMetadataReprofiledEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.runtimeDatasetBindingId) ?: RuntimeDatasetMetadataCatalogReadModelProjection().apply {
                this.runtimeDatasetBindingId = event.runtimeDatasetBindingId
        }
            entity.runtimeDatasetBindingId = event.runtimeDatasetBindingId
            entity.metadataReportId = event.metadataReportId
            entity.datasetId = event.datasetId
            entity.organizationId = event.organizationId
            event.organizationName?.let { entity.organizationName = it }
            entity.runtimeId = event.runtimeId
            event.runtimeName?.let { entity.runtimeName = it }
            entity.featureSchemaId = event.featureSchemaId
            event.featureDomain?.let { entity.featureDomain = it }
            event.featureSchemaVersion?.let { entity.featureSchemaVersion = it }
            entity.datasetName = event.datasetName
            entity.sampleCount = event.sampleCount
            entity.featureCount = event.featureCount
            event.schemaCompatible?.let { entity.schemaCompatible = it }
            event.labelCompatible?.let { entity.labelCompatible = it }
            event.missingValueRate?.let { entity.missingValueRate = it }
            event.duplicateRate?.let { entity.duplicateRate = it }
            event.qualityScore?.let { entity.qualityScore = it }
            event.nonIidScore?.let { entity.nonIidScore = it }
            event.classBalanceScore?.let { entity.classBalanceScore = it }
            entity.profilingStatus = "MetadataReported"
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

}

@Configuration(proxyBeanMethods = false)
class RuntimeDatasetMetadataCatalogReadModelProjectionUpdaterConfiguration {
    @Bean
    @ConditionalOnMissingBean(RuntimeDatasetMetadataCatalogReadModelProjectionUpdater::class)
    fun defaultRuntimeDatasetMetadataCatalogReadModelProjectionUpdater(
        repository: RuntimeDatasetMetadataCatalogReadModelRepository
    ): RuntimeDatasetMetadataCatalogReadModelProjectionUpdater =
        DefaultRuntimeDatasetMetadataCatalogReadModelProjectionUpdater(repository)
}

@Namespace("readmodel-runtime-dataset-metadata-catalog")
@Component
class RuntimeDatasetMetadataCatalogReadModelProjector(
    private val updater: RuntimeDatasetMetadataCatalogReadModelProjectionUpdater
) {
    @EventHandler
    fun on(
        event: OrganizationRegisteredEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: FeatureSchemaDefinedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: DatasetMetadataReportedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: DatasetMetadataReprofiledEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }
}
