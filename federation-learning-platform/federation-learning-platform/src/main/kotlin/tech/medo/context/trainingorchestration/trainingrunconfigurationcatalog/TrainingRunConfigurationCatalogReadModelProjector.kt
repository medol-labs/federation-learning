package tech.medo.trainingorchestration.trainingrunconfigurationcatalog

import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.axonframework.messaging.eventhandling.EventMessage
import org.axonframework.messaging.core.annotation.Namespace
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.shared.application.metadata.ProjectionMetadata


import tech.medo.federationmanagement.events.FederationCreatedEvent
import tech.medo.datasetgovernance.events.FeatureSchemaDefinedEvent
import tech.medo.trainingorchestration.events.TrainingRunConfigurationDefinedEvent
import tech.medo.trainingorchestration.events.TrainingRunConfigurationUpdatedEvent
import tech.medo.trainingorchestration.events.TrainingRunConfigurationLockedEvent
import tech.medo.trainingorchestration.domain.states.TrainingRunConfigurationStateEnum


interface TrainingRunConfigurationCatalogReadModelProjectionUpdater {
    fun update(
        event: FederationCreatedEvent,
        message: EventMessage
    )

    fun update(
        event: FeatureSchemaDefinedEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingRunConfigurationDefinedEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingRunConfigurationUpdatedEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingRunConfigurationLockedEvent,
        message: EventMessage
    )
}

open class DefaultTrainingRunConfigurationCatalogReadModelProjectionUpdater(
    private val repository: TrainingRunConfigurationCatalogReadModelRepository
) : TrainingRunConfigurationCatalogReadModelProjectionUpdater {
    open override fun update(
        event: FederationCreatedEvent,
        message: EventMessage
    ) {
        // Skipped: FederationCreatedEvent does not provide enough key fields to locate TrainingRunConfigurationCatalogReadModelProjection.
    }

    open override fun update(
        event: FeatureSchemaDefinedEvent,
        message: EventMessage
    ) {
        // Skipped: FeatureSchemaDefinedEvent does not provide enough key fields to locate TrainingRunConfigurationCatalogReadModelProjection.
    }

    @Transactional
    open override fun update(
        event: TrainingRunConfigurationDefinedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.trainingRunConfigurationId) ?: TrainingRunConfigurationCatalogReadModelProjection().apply {
                this.trainingRunConfigurationId = event.trainingRunConfigurationId
        }
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.configurationName = event.configurationName
            entity.federationId = event.federationId
            entity.featureSchemaId = event.featureSchemaId
            entity.initialModelId = event.initialModelId
            entity.initialModelName = event.initialModelName
            entity.initialModelPlugin = event.initialModelPlugin
            entity.initialModelVersion = event.initialModelVersion
            entity.federationName = event.federationName
            entity.featureDomain = event.featureDomain
            entity.featureSchemaVersion = event.featureSchemaVersion
            entity.initialModelArtifactUri = event.initialModelArtifactUri
            entity.initialModelRegistryRef = event.initialModelRegistryRef
            entity.initialModelFormat = event.initialModelFormat
            entity.initialModelArtifactDigest = event.initialModelArtifactDigest
            entity.initialModelSignatureUri = event.initialModelSignatureUri
            entity.runtimeEngineProfileId = event.runtimeEngineProfileId
            entity.runtimeEngineProfileName = event.runtimeEngineProfileName
            entity.runtimeEnginePluginProfile = event.runtimeEnginePluginProfile
            entity.runtimeEngineImage = event.runtimeEngineImage
            entity.runtimeEngineImageDigest = event.runtimeEngineImageDigest
            entity.strategyName = event.strategyName
            entity.aggregationAlgorithm = event.aggregationAlgorithm
            entity.personalizationMode = event.personalizationMode
            entity.personalizationScope = event.personalizationScope
            entity.personalizedArtifactPolicy = event.personalizedArtifactPolicy
            entity.personalizationMetric = event.personalizationMetric
            entity.minimumPersonalizationLift = event.minimumPersonalizationLift
            entity.maxRounds = event.maxRounds
            entity.minimumNodesPerRound = event.minimumNodesPerRound
            entity.roundTimeoutSeconds = event.roundTimeoutSeconds
            entity.nodeResponseTimeoutSeconds = event.nodeResponseTimeoutSeconds
            entity.localEpochs = event.localEpochs
            entity.batchSize = event.batchSize
            entity.learningRate = event.learningRate
            entity.optimizer = event.optimizer
            entity.lossFunction = event.lossFunction
            entity.modelInputConfig = event.modelInputConfig
            entity.gradientClippingNorm = event.gradientClippingNorm
            entity.secureAggregationRequired = event.secureAggregationRequired
            entity.minimumAccuracy = event.minimumAccuracy
            entity.minimumFairnessScore = event.minimumFairnessScore
            entity.state = TrainingRunConfigurationStateEnum.Draft
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: TrainingRunConfigurationUpdatedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.trainingRunConfigurationId) ?: TrainingRunConfigurationCatalogReadModelProjection().apply {
                this.trainingRunConfigurationId = event.trainingRunConfigurationId
        }
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.configurationName = event.configurationName
            entity.federationId = event.federationId
            entity.featureSchemaId = event.featureSchemaId
            entity.initialModelId = event.initialModelId
            entity.initialModelName = event.initialModelName
            entity.initialModelPlugin = event.initialModelPlugin
            entity.initialModelVersion = event.initialModelVersion
            entity.federationName = event.federationName
            entity.featureDomain = event.featureDomain
            entity.featureSchemaVersion = event.featureSchemaVersion
            entity.initialModelArtifactUri = event.initialModelArtifactUri
            entity.initialModelRegistryRef = event.initialModelRegistryRef
            entity.initialModelFormat = event.initialModelFormat
            entity.initialModelArtifactDigest = event.initialModelArtifactDigest
            entity.initialModelSignatureUri = event.initialModelSignatureUri
            entity.runtimeEngineProfileId = event.runtimeEngineProfileId
            entity.runtimeEngineProfileName = event.runtimeEngineProfileName
            entity.runtimeEnginePluginProfile = event.runtimeEnginePluginProfile
            entity.runtimeEngineImage = event.runtimeEngineImage
            entity.runtimeEngineImageDigest = event.runtimeEngineImageDigest
            entity.strategyName = event.strategyName
            entity.aggregationAlgorithm = event.aggregationAlgorithm
            entity.personalizationMode = event.personalizationMode
            entity.personalizationScope = event.personalizationScope
            entity.personalizedArtifactPolicy = event.personalizedArtifactPolicy
            entity.personalizationMetric = event.personalizationMetric
            entity.minimumPersonalizationLift = event.minimumPersonalizationLift
            entity.maxRounds = event.maxRounds
            entity.minimumNodesPerRound = event.minimumNodesPerRound
            entity.roundTimeoutSeconds = event.roundTimeoutSeconds
            entity.nodeResponseTimeoutSeconds = event.nodeResponseTimeoutSeconds
            entity.localEpochs = event.localEpochs
            entity.batchSize = event.batchSize
            entity.learningRate = event.learningRate
            entity.optimizer = event.optimizer
            entity.lossFunction = event.lossFunction
            entity.modelInputConfig = event.modelInputConfig
            entity.gradientClippingNorm = event.gradientClippingNorm
            entity.secureAggregationRequired = event.secureAggregationRequired
            entity.minimumAccuracy = event.minimumAccuracy
            entity.minimumFairnessScore = event.minimumFairnessScore
            entity.updateReason = event.updateReason
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: TrainingRunConfigurationLockedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.trainingRunConfigurationId) ?: TrainingRunConfigurationCatalogReadModelProjection().apply {
                this.trainingRunConfigurationId = event.trainingRunConfigurationId
        }
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.state = TrainingRunConfigurationStateEnum.Locked
            entity.lockedByTrainingJobId = event.trainingJobId
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

}

@Configuration(proxyBeanMethods = false)
class TrainingRunConfigurationCatalogReadModelProjectionUpdaterConfiguration {
    @Bean
    @ConditionalOnMissingBean(TrainingRunConfigurationCatalogReadModelProjectionUpdater::class)
    fun defaultTrainingRunConfigurationCatalogReadModelProjectionUpdater(
        repository: TrainingRunConfigurationCatalogReadModelRepository
    ): TrainingRunConfigurationCatalogReadModelProjectionUpdater =
        DefaultTrainingRunConfigurationCatalogReadModelProjectionUpdater(repository)
}

@Namespace("readmodel-training-run-configuration-catalog")
@Component
class TrainingRunConfigurationCatalogReadModelProjector(
    private val updater: TrainingRunConfigurationCatalogReadModelProjectionUpdater
) {
    @EventHandler
    fun on(
        event: FederationCreatedEvent,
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
        event: TrainingRunConfigurationDefinedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: TrainingRunConfigurationUpdatedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: TrainingRunConfigurationLockedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }
}
