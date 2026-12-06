package tech.medo.infrastructure.secondary.datasetgovernance.featureschemacatalog

import org.axonframework.messaging.eventhandling.EventMessage
import org.springframework.stereotype.Component
import org.springframework.data.domain.Pageable
import tech.jhipster.service.filter.BooleanFilter
import tech.jhipster.service.filter.StringFilter
import tech.medo.datasetgovernance.featureschemacatalog.FeatureSchemaCatalogReadModelCriteria
import tech.medo.datasetgovernance.currentrecommendedfeatureschemacatalog.CurrentRecommendedFeatureSchemaCatalogReadModelRepository
import org.springframework.transaction.annotation.Transactional
import tech.medo.datasetgovernance.events.CurrentRecommendedFeatureSchemaVersionMarkedEvent
import tech.medo.datasetgovernance.events.FeatureSchemaDefinedEvent
import tech.medo.datasetgovernance.events.FeatureSchemaDeprecatedEvent
import tech.medo.datasetgovernance.events.FeatureSchemaPublishedEvent
import tech.medo.datasetgovernance.events.FeatureSchemaRetiredEvent
import tech.medo.datasetgovernance.events.FeatureSchemaVersionSupersededEvent
import tech.medo.datasetgovernance.featureschemacatalog.FeatureSchemaCatalogReadModelProjection
import tech.medo.datasetgovernance.featureschemacatalog.FeatureSchemaCatalogReadModelProjectionUpdater
import tech.medo.datasetgovernance.featureschemacatalog.FeatureSchemaCatalogReadModelRepository
import tech.medo.datasetgovernance.featureschemacatalog.toReadModel
import tech.medo.shared.application.metadata.ProjectionMetadata
import tech.medo.shared.application.outbox.MedolOutboxAppender

@Component
class FeatureSchemaCatalogReadModelOutboxProjectionUpdater(
    private val repository: FeatureSchemaCatalogReadModelRepository,
    private val outbox: MedolOutboxAppender,
    private val recommendations: CurrentRecommendedFeatureSchemaCatalogReadModelRepository
) : FeatureSchemaCatalogReadModelProjectionUpdater {
    @Transactional
    override fun update(
        event: FeatureSchemaDefinedEvent,
        message: EventMessage
    ) {
        val entity = repository.findProjectionById(event.featureSchemaId) ?: FeatureSchemaCatalogReadModelProjection().apply {
            featureSchemaId = event.featureSchemaId
        }
        entity.featureSchemaId = event.featureSchemaId
        entity.featureDomain = event.featureDomain
        entity.version = event.version
        entity.dataModality = event.dataModality
        entity.features = event.features
        entity.labels = event.labels
        entity.featureCount = event.features.size
        entity.recommendedForDomain = false
        entity.schemaStatus = "Draft"
        ProjectionMetadata.assign(entity, message)
        saveAndPublish(entity, event.featureSchemaId.toString(), message)
    }

    @Transactional
    override fun update(
        event: FeatureSchemaPublishedEvent,
        message: EventMessage
    ) {
        val entity = repository.findProjectionById(event.featureSchemaId) ?: FeatureSchemaCatalogReadModelProjection().apply {
            featureSchemaId = event.featureSchemaId
        }
        entity.featureSchemaId = event.featureSchemaId
        entity.schemaStatus = "Published"
        ProjectionMetadata.assign(entity, message)
        saveAndPublish(entity, event.featureSchemaId.toString(), message)
    }

    @Transactional
    override fun update(
        event: FeatureSchemaDeprecatedEvent,
        message: EventMessage
    ) {
        val entity = repository.findProjectionById(event.featureSchemaId) ?: FeatureSchemaCatalogReadModelProjection().apply {
            featureSchemaId = event.featureSchemaId
        }
        entity.featureSchemaId = event.featureSchemaId
        entity.schemaStatus = "Deprecated"
        clearRecommendation(entity)
        ProjectionMetadata.assign(entity, message)
        saveAndPublish(entity, event.featureSchemaId.toString(), message)
    }

    @Transactional
    override fun update(
        event: FeatureSchemaRetiredEvent,
        message: EventMessage
    ) {
        val entity = repository.findProjectionById(event.featureSchemaId) ?: FeatureSchemaCatalogReadModelProjection().apply {
            featureSchemaId = event.featureSchemaId
        }
        entity.featureSchemaId = event.featureSchemaId
        entity.schemaStatus = "Retired"
        clearRecommendation(entity)
        ProjectionMetadata.assign(entity, message)
        saveAndPublish(entity, event.featureSchemaId.toString(), message)
    }

    @Transactional
    override fun update(
        event: FeatureSchemaVersionSupersededEvent,
        message: EventMessage
    ) {
        val entity = repository.findProjectionById(event.featureSchemaId) ?: FeatureSchemaCatalogReadModelProjection().apply {
            featureSchemaId = event.featureSchemaId
        }
        entity.featureSchemaId = event.featureSchemaId
        entity.featureDomain = event.featureDomain
        entity.supersededByFeatureSchemaId = event.supersededByFeatureSchemaId
        ProjectionMetadata.assign(entity, message)
        saveAndPublish(entity, event.featureSchemaId.toString(), message)
    }

    @Transactional
    override fun update(
        event: CurrentRecommendedFeatureSchemaVersionMarkedEvent,
        message: EventMessage
    ) {
        val entity = repository.findProjectionById(event.featureSchemaId) ?: return
        if (entity.schemaStatus != "Published" || entity.featureDomain != event.featureDomain) return
        val criteria = FeatureSchemaCatalogReadModelCriteria().apply {
            featureDomain = StringFilter().apply { setEquals(event.featureDomain) }
            recommendedForDomain = BooleanFilter().apply { setEquals(true) }
        }
        repository.findAllByCriteria(criteria, Pageable.unpaged()).content
            .mapNotNull { it.featureSchemaId }
            .filter { it != event.featureSchemaId }
            .forEach { id ->
                repository.findProjectionById(id)?.let { previous ->
                    previous.recommendedForDomain = false
                    ProjectionMetadata.assign(previous, message)
                    saveAndPublish(previous, id.toString(), message)
                }
            }
        entity.recommendedForDomain = true
        ProjectionMetadata.assign(entity, message)
        saveAndPublish(entity, event.featureSchemaId.toString(), message)
    }

    private fun clearRecommendation(entity: FeatureSchemaCatalogReadModelProjection) {
        entity.recommendedForDomain = false
        val domain = entity.featureDomain ?: return
        val current = recommendations.findProjectionById(domain) ?: return
        if (current.recommendedFeatureSchemaId == entity.featureSchemaId) {
            current.recommendedFeatureSchemaId = null
            current.recommendedVersion = null
            current.recommendationNote = null
            current.recommendedAt = null
            recommendations.save(current)
        }
    }

    private fun saveAndPublish(
        entity: FeatureSchemaCatalogReadModelProjection,
        readModelKey: String,
        message: EventMessage
    ) {
        if (entity.supersededByFeatureSchemaId == entity.featureSchemaId) {
            entity.supersededByFeatureSchemaId = null
        }
        repository.save(entity)
        outbox.appendReadModel(
            sourceContext = "DatasetGovernance",
            sourceReadModel = "FeatureSchemaCatalog",
            readModelKey = readModelKey,
            operation = "UPSERT",
            payload = entity.toReadModel(),
            message = message
        )
    }
}
