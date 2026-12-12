package tech.medo.datasetgovernance.currentrecommendedfeatureschemacatalog

import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.axonframework.messaging.eventhandling.EventMessage
import org.axonframework.messaging.core.annotation.Namespace
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.shared.application.metadata.ProjectionMetadata


import tech.medo.datasetgovernance.events.CurrentRecommendedFeatureSchemaVersionMarkedEvent



interface CurrentRecommendedFeatureSchemaCatalogReadModelProjectionUpdater {
    fun update(
        event: CurrentRecommendedFeatureSchemaVersionMarkedEvent,
        message: EventMessage
    )
}

open class DefaultCurrentRecommendedFeatureSchemaCatalogReadModelProjectionUpdater(
    private val repository: CurrentRecommendedFeatureSchemaCatalogReadModelRepository
) : CurrentRecommendedFeatureSchemaCatalogReadModelProjectionUpdater {
    @Transactional
    open override fun update(
        event: CurrentRecommendedFeatureSchemaVersionMarkedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.featureDomain) ?: CurrentRecommendedFeatureSchemaCatalogReadModelProjection().apply {
                this.featureDomain = event.featureDomain
        }
            entity.featureDomain = event.featureDomain
            entity.recommendedVersion = event.recommendedVersion
            event.recommendationNote?.let { entity.recommendationNote = it }
            entity.recommendedFeatureSchemaId = event.featureSchemaId
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

}

@Configuration(proxyBeanMethods = false)
class CurrentRecommendedFeatureSchemaCatalogReadModelProjectionUpdaterConfiguration {
    @Bean
    @ConditionalOnMissingBean(CurrentRecommendedFeatureSchemaCatalogReadModelProjectionUpdater::class)
    fun defaultCurrentRecommendedFeatureSchemaCatalogReadModelProjectionUpdater(
        repository: CurrentRecommendedFeatureSchemaCatalogReadModelRepository
    ): CurrentRecommendedFeatureSchemaCatalogReadModelProjectionUpdater =
        DefaultCurrentRecommendedFeatureSchemaCatalogReadModelProjectionUpdater(repository)
}

@Namespace("readmodel-current-recommended-feature-schema-catalog")
@Component
class CurrentRecommendedFeatureSchemaCatalogReadModelProjector(
    private val updater: CurrentRecommendedFeatureSchemaCatalogReadModelProjectionUpdater
) {
    @EventHandler
    fun on(
        event: CurrentRecommendedFeatureSchemaVersionMarkedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }
}
