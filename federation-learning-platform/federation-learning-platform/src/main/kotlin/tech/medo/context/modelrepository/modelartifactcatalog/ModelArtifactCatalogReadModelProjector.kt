package tech.medo.modelrepository.modelartifactcatalog

import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.axonframework.messaging.eventhandling.EventMessage
import org.axonframework.messaging.core.annotation.Namespace
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.shared.application.metadata.ProjectionMetadata


import tech.medo.modelrepository.events.ModelArtifactRegisteredEvent
import tech.medo.modelrepository.events.FederatedModelArtifactRegisteredEvent
import tech.medo.modelrepository.events.PersonalizedModelArtifactRegisteredEvent
import tech.medo.trainingorchestration.events.TrainingJobCreatedEvent
import tech.medo.trainingorchestration.events.GlobalModelUpdatedEvent
import tech.medo.modelrepository.domain.states.ModelArtifactStateEnum
import java.time.LocalDateTime
import java.time.ZoneOffset


interface ModelArtifactCatalogReadModelProjectionUpdater {
    fun update(
        event: ModelArtifactRegisteredEvent,
        message: EventMessage
    )

    fun update(
        event: FederatedModelArtifactRegisteredEvent,
        message: EventMessage
    )

    fun update(
        event: PersonalizedModelArtifactRegisteredEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingJobCreatedEvent,
        message: EventMessage
    )

    fun update(
        event: GlobalModelUpdatedEvent,
        message: EventMessage
    )
}

open class DefaultModelArtifactCatalogReadModelProjectionUpdater(
    private val repository: ModelArtifactCatalogReadModelRepository
) : ModelArtifactCatalogReadModelProjectionUpdater {
    @Transactional
    open override fun update(
        event: ModelArtifactRegisteredEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.modelId) ?: ModelArtifactCatalogReadModelProjection().apply {
                this.modelId = event.modelId
        }
            entity.modelId = event.modelId
            entity.modelName = event.modelName
            entity.modelPlugin = event.modelPlugin
            entity.modelVersion = event.modelVersion
            event.modelDescription?.let { entity.modelDescription = it }
            entity.sourceType = event.sourceType
            entity.modelArtifactUri = event.modelArtifactUri
            entity.modelRegistryRef = event.modelRegistryRef
            entity.modelFormat = event.modelFormat
            entity.modelArtifactDigest = event.modelArtifactDigest
            event.modelSignatureUri?.let { entity.modelSignatureUri = it }
            event.modelSizeBytes?.let { entity.modelSizeBytes = it }
            entity.state = ModelArtifactStateEnum.Registered
            entity.baseGlobalModelId = event.modelId
            entity.registeredAt = eventTime(message)
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: FederatedModelArtifactRegisteredEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.modelId) ?: ModelArtifactCatalogReadModelProjection().apply {
                this.modelId = event.modelId
        }
            entity.modelId = event.modelId
            entity.modelName = event.modelName
            entity.modelPlugin = event.modelPlugin
            entity.modelVersion = event.modelVersion
            event.modelDescription?.let { entity.modelDescription = it }
            entity.sourceType = event.sourceType
            entity.modelScope = event.modelScope
            entity.modelArtifactUri = event.modelArtifactUri
            entity.modelRegistryRef = event.modelRegistryRef
            entity.modelFormat = event.modelFormat
            entity.modelArtifactDigest = event.modelArtifactDigest
            event.modelSignatureUri?.let { entity.modelSignatureUri = it }
            event.modelSizeBytes?.let { entity.modelSizeBytes = it }
            entity.trainingJobId = event.trainingJobId
            entity.roundId = event.roundId
            entity.trainingJobObjective = event.trainingJobObjective
            entity.state = ModelArtifactStateEnum.Registered
            entity.baseGlobalModelId = event.modelId
            entity.registeredAt = eventTime(message)
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: PersonalizedModelArtifactRegisteredEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.modelId) ?: ModelArtifactCatalogReadModelProjection().apply {
                this.modelId = event.modelId
        }
            entity.modelId = event.modelId
            entity.modelName = event.modelName
            entity.modelPlugin = event.modelPlugin
            entity.modelVersion = event.modelVersion
            event.modelDescription?.let { entity.modelDescription = it }
            entity.sourceType = event.sourceType
            entity.modelScope = event.modelScope
            entity.modelArtifactUri = event.modelArtifactUri
            entity.modelRegistryRef = event.modelRegistryRef
            entity.modelFormat = event.modelFormat
            entity.modelArtifactDigest = event.modelArtifactDigest
            event.modelSignatureUri?.let { entity.modelSignatureUri = it }
            event.modelSizeBytes?.let { entity.modelSizeBytes = it }
            event.personalizedModelStorageLocation?.let { entity.personalizedModelStorageLocation = it }
            event.platformManagedArtifactRef?.let { entity.platformManagedArtifactRef = it }
            entity.trainingJobId = event.trainingJobId
            entity.roundId = event.roundId
            event.trainingJobObjective?.let { entity.trainingJobObjective = it }
            event.personalizationMode?.let { entity.personalizationMode = it }
            event.personalizationTargetType?.let { entity.personalizationTargetType = it }
            event.personalizationTargetId?.let { entity.personalizationTargetId = it }
            event.personalizationCohortId?.let { entity.personalizationCohortId = it }
            event.baseGlobalModelId?.let { entity.baseGlobalModelId = it }
            entity.state = ModelArtifactStateEnum.Registered
            entity.registeredAt = eventTime(message)
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    open override fun update(
        event: TrainingJobCreatedEvent,
        message: EventMessage
    ) {
        // Skipped: TrainingJobCreatedEvent does not provide enough key fields to locate ModelArtifactCatalogReadModelProjection.
    }

    open override fun update(
        event: GlobalModelUpdatedEvent,
        message: EventMessage
    ) {
        // Skipped: GlobalModelUpdatedEvent does not provide enough key fields to locate ModelArtifactCatalogReadModelProjection.
    }

    private fun eventTime(message: EventMessage): LocalDateTime =
        LocalDateTime.ofInstant(message.timestamp(), ZoneOffset.UTC)

}

@Configuration(proxyBeanMethods = false)
class ModelArtifactCatalogReadModelProjectionUpdaterConfiguration {
    @Bean
    @ConditionalOnMissingBean(ModelArtifactCatalogReadModelProjectionUpdater::class)
    fun defaultModelArtifactCatalogReadModelProjectionUpdater(
        repository: ModelArtifactCatalogReadModelRepository
    ): ModelArtifactCatalogReadModelProjectionUpdater =
        DefaultModelArtifactCatalogReadModelProjectionUpdater(repository)
}

@Namespace("readmodel-model-artifact-catalog")
@Component
class ModelArtifactCatalogReadModelProjector(
    private val updater: ModelArtifactCatalogReadModelProjectionUpdater
) {
    @EventHandler
    fun on(
        event: ModelArtifactRegisteredEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: FederatedModelArtifactRegisteredEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: PersonalizedModelArtifactRegisteredEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: TrainingJobCreatedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: GlobalModelUpdatedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }
}
