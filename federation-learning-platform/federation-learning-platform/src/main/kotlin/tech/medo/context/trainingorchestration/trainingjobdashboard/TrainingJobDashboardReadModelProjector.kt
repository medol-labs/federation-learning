package tech.medo.trainingorchestration.trainingjobdashboard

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
import tech.medo.trainingorchestration.events.TrainingJobCreatedEvent
import tech.medo.trainingorchestration.events.TrainingJobSubmittedEvent
import tech.medo.trainingorchestration.events.TrainingJobPausedEvent
import tech.medo.trainingorchestration.events.TrainingJobResumedEvent
import tech.medo.trainingorchestration.events.TrainingJobCanceledEvent
import tech.medo.trainingorchestration.events.TrainingJobCompletedEvent
import tech.medo.trainingorchestration.events.TrainingJobQualityRejectedEvent
import tech.medo.trainingorchestration.events.TrainingRoundStartedEvent
import tech.medo.trainingorchestration.events.TrainingRoundCompletedEvent
import tech.medo.trainingorchestration.events.ParticipantExecutionStatusRecordedEvent
import tech.medo.trainingorchestration.domain.states.TrainingJobStateEnum


interface TrainingJobDashboardReadModelProjectionUpdater {
    fun update(
        event: FederationCreatedEvent,
        message: EventMessage
    )

    fun update(
        event: FeatureSchemaDefinedEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingJobCreatedEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingJobSubmittedEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingJobPausedEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingJobResumedEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingJobCanceledEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingJobCompletedEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingJobQualityRejectedEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingRoundStartedEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingRoundCompletedEvent,
        message: EventMessage
    )

    fun update(
        event: ParticipantExecutionStatusRecordedEvent,
        message: EventMessage
    )
}

open class DefaultTrainingJobDashboardReadModelProjectionUpdater(
    private val repository: TrainingJobDashboardReadModelRepository
) : TrainingJobDashboardReadModelProjectionUpdater {
    open override fun update(
        event: FederationCreatedEvent,
        message: EventMessage
    ) {
        // Skipped: FederationCreatedEvent does not provide enough key fields to locate TrainingJobDashboardReadModelProjection.
    }

    open override fun update(
        event: FeatureSchemaDefinedEvent,
        message: EventMessage
    ) {
        // Skipped: FeatureSchemaDefinedEvent does not provide enough key fields to locate TrainingJobDashboardReadModelProjection.
    }

    @Transactional
    open override fun update(
        event: TrainingJobCreatedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.trainingJobId) ?: TrainingJobDashboardReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
        }
            entity.trainingJobId = event.trainingJobId
            entity.federationId = event.federationId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            event.federationName?.let { entity.federationName = it }
            event.featureDomain?.let { entity.featureDomain = it }
            event.featureSchemaVersion?.let { entity.featureSchemaVersion = it }
            entity.objective = event.objective
            entity.state = TrainingJobStateEnum.Draft
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: TrainingJobSubmittedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.trainingJobId) ?: TrainingJobDashboardReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
        }
            entity.trainingJobId = event.trainingJobId
            entity.federationId = event.federationId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            event.federationName?.let { entity.federationName = it }
            event.featureDomain?.let { entity.featureDomain = it }
            event.featureSchemaVersion?.let { entity.featureSchemaVersion = it }
            entity.objective = event.objective
            entity.state = TrainingJobStateEnum.Submitted
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: TrainingJobPausedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.trainingJobId) ?: TrainingJobDashboardReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
        }
            entity.trainingJobId = event.trainingJobId
            entity.state = TrainingJobStateEnum.Paused
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: TrainingJobResumedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.trainingJobId) ?: TrainingJobDashboardReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
        }
            entity.trainingJobId = event.trainingJobId
            entity.state = TrainingJobStateEnum.Running
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: TrainingJobCanceledEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.trainingJobId) ?: TrainingJobDashboardReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
        }
            entity.trainingJobId = event.trainingJobId
            entity.state = TrainingJobStateEnum.Canceled
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: TrainingJobCompletedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.trainingJobId) ?: TrainingJobDashboardReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
        }
            entity.trainingJobId = event.trainingJobId
            entity.finalModelId = event.finalModelId
            entity.stopReason = event.stopReason
            entity.state = TrainingJobStateEnum.Completed
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: TrainingJobQualityRejectedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.trainingJobId) ?: TrainingJobDashboardReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
        }
            entity.trainingJobId = event.trainingJobId
            entity.blockedReason = event.blockedReason
            entity.stopReason = event.stopReason
            entity.state = TrainingJobStateEnum.Failed
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: TrainingRoundStartedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.trainingJobId) ?: TrainingJobDashboardReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
        }
            entity.trainingJobId = event.trainingJobId
            entity.federationId = event.federationId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            event.federationName?.let { entity.federationName = it }
            event.featureDomain?.let { entity.featureDomain = it }
            event.featureSchemaVersion?.let { entity.featureSchemaVersion = it }
            event.aggregationAlgorithm?.let { entity.aggregationAlgorithm = it }
            event.personalizationMode?.let { entity.personalizationMode = it }
            event.personalizationScope?.let { entity.personalizationScope = it }
            event.personalizedArtifactPolicy?.let { entity.personalizedArtifactPolicy = it }
            entity.secureAggregationRequired = event.secureAggregationRequired
            entity.minimumNodesPerRound = event.minimumNodesPerRound
            entity.maxRounds = event.maxRounds
            entity.currentRoundNumber = event.roundNumber
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: TrainingRoundCompletedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.trainingJobId) ?: TrainingJobDashboardReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
        }
            entity.trainingJobId = event.trainingJobId
            entity.federationId = event.federationId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            entity.maxRounds = event.maxRounds
            entity.globalAccuracy = event.globalAccuracy
            event.bestIteration?.let { entity.bestIteration = it }
            entity.selectionMetric = event.selectionMetric
            event.bestScore?.let { entity.bestScore = it }
            entity.stopReason = event.stopReason
            entity.currentRoundNumber = event.roundNumber
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: ParticipantExecutionStatusRecordedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.trainingJobId) ?: TrainingJobDashboardReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
        }
            entity.trainingJobId = event.trainingJobId
            entity.currentRoundNumber = event.roundNumber
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

}

@Configuration(proxyBeanMethods = false)
class TrainingJobDashboardReadModelProjectionUpdaterConfiguration {
    @Bean
    @ConditionalOnMissingBean(TrainingJobDashboardReadModelProjectionUpdater::class)
    fun defaultTrainingJobDashboardReadModelProjectionUpdater(
        repository: TrainingJobDashboardReadModelRepository
    ): TrainingJobDashboardReadModelProjectionUpdater =
        DefaultTrainingJobDashboardReadModelProjectionUpdater(repository)
}

@Namespace("readmodel-training-job-dashboard")
@Component
class TrainingJobDashboardReadModelProjector(
    private val updater: TrainingJobDashboardReadModelProjectionUpdater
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
        event: TrainingJobCreatedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: TrainingJobSubmittedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: TrainingJobPausedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: TrainingJobResumedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: TrainingJobCanceledEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: TrainingJobCompletedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: TrainingJobQualityRejectedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: TrainingRoundStartedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: TrainingRoundCompletedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: ParticipantExecutionStatusRecordedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }
}
