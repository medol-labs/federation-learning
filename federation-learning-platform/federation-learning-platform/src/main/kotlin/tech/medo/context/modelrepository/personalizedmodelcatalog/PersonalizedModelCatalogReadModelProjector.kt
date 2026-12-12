package tech.medo.modelrepository.personalizedmodelcatalog

import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.axonframework.messaging.eventhandling.EventMessage
import org.axonframework.messaging.core.annotation.Namespace
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.shared.application.metadata.ProjectionMetadata


import tech.medo.trainingorchestration.events.PersonalizedModelResultRecordedEvent



interface PersonalizedModelCatalogReadModelProjectionUpdater {
    fun update(
        event: PersonalizedModelResultRecordedEvent,
        message: EventMessage
    )
}

open class DefaultPersonalizedModelCatalogReadModelProjectionUpdater(
    private val repository: PersonalizedModelCatalogReadModelRepository
) : PersonalizedModelCatalogReadModelProjectionUpdater {
    @Transactional
    open override fun update(
        event: PersonalizedModelResultRecordedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.personalizedModelId) ?: PersonalizedModelCatalogReadModelProjection().apply {
                this.personalizedModelId = event.personalizedModelId
        }
            entity.personalizedModelId = event.personalizedModelId
            event.modelUpdateSubmissionId?.let { entity.modelUpdateSubmissionId = it }
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.roundId = event.roundId
            entity.roundNumber = event.roundNumber
            entity.runtimeId = event.runtimeId
            entity.featureSchemaId = event.featureSchemaId
            event.personalizationMode?.let { entity.personalizationMode = it }
            event.personalizationScope?.let { entity.personalizationScope = it }
            event.personalizedArtifactPolicy?.let { entity.personalizedArtifactPolicy = it }
            event.personalizationMetric?.let { entity.personalizationMetric = it }
            event.minimumPersonalizationLift?.let { entity.minimumPersonalizationLift = it }
            event.personalizationTargetType?.let { entity.personalizationTargetType = it }
            event.personalizationTargetId?.let { entity.personalizationTargetId = it }
            event.personalizationCohortId?.let { entity.personalizationCohortId = it }
            event.personalizationProfileId?.let { entity.personalizationProfileId = it }
            entity.personalizedModelArtifactRef = event.personalizedModelArtifactRef
            entity.personalizedModelArtifactDigest = event.personalizedModelArtifactDigest
            entity.personalizedModelStorageLocation = event.personalizedModelStorageLocation
            event.platformManagedArtifactRef?.let { entity.platformManagedArtifactRef = it }
            event.personalizedMetricsArtifactRef?.let { entity.personalizedMetricsArtifactRef = it }
            event.personalizedAccuracy?.let { entity.personalizedAccuracy = it }
            event.personalizationLift?.let { entity.personalizationLift = it }
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

}

@Configuration(proxyBeanMethods = false)
class PersonalizedModelCatalogReadModelProjectionUpdaterConfiguration {
    @Bean
    @ConditionalOnMissingBean(PersonalizedModelCatalogReadModelProjectionUpdater::class)
    fun defaultPersonalizedModelCatalogReadModelProjectionUpdater(
        repository: PersonalizedModelCatalogReadModelRepository
    ): PersonalizedModelCatalogReadModelProjectionUpdater =
        DefaultPersonalizedModelCatalogReadModelProjectionUpdater(repository)
}

@Namespace("readmodel-personalized-model-catalog")
@Component
class PersonalizedModelCatalogReadModelProjector(
    private val updater: PersonalizedModelCatalogReadModelProjectionUpdater
) {
    @EventHandler
    fun on(
        event: PersonalizedModelResultRecordedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }
}
