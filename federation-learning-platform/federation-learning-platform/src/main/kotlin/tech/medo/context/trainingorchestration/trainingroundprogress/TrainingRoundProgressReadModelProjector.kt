package tech.medo.trainingorchestration.trainingroundprogress

import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.axonframework.messaging.eventhandling.EventMessage
import org.axonframework.messaging.core.annotation.Namespace
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.shared.application.metadata.ProjectionMetadata


import tech.medo.datasetgovernance.events.FeatureSchemaDefinedEvent
import tech.medo.trainingorchestration.events.TrainingJobCreatedEvent
import tech.medo.trainingorchestration.events.TrainingRoundParticipantsSelectedEvent
import tech.medo.trainingorchestration.events.TrainingRoundParticipantSelectionFailedEvent
import tech.medo.trainingorchestration.events.TrainingRoundStartedEvent
import tech.medo.trainingorchestration.events.TrainingRoundStartFailedEvent
import tech.medo.trainingorchestration.events.ParticipantExecutionPlanGeneratedEvent
import tech.medo.trainingorchestration.events.ParticipantExecutionPlanDispatchedEvent
import tech.medo.trainingorchestration.events.ModelUpdateSubmissionReceivedEvent
import tech.medo.trainingorchestration.events.ModelUpdateSubmissionAcceptedEvent
import tech.medo.trainingorchestration.events.ModelUpdateSubmissionRejectedEvent
import tech.medo.trainingorchestration.events.PlainModelAggregationFailedEvent
import tech.medo.trainingorchestration.events.SecureAggregationRequestedEvent
import tech.medo.trainingorchestration.events.GlobalModelUpdatedEvent
import tech.medo.trainingorchestration.events.GlobalModelEvaluationSubmittedEvent
import tech.medo.trainingorchestration.events.GlobalModelEvaluationFailedEvent
import tech.medo.trainingorchestration.events.GlobalModelEvaluationRetryRequestedEvent
import tech.medo.trainingorchestration.events.TrainingRoundCompletedEvent
import tech.medo.trainingorchestration.events.ParticipantExecutionStatusRecordedEvent
import tech.medo.trainingorchestration.events.TrainingRoundFailedEvent
import tech.medo.trainingorchestration.domain.states.TrainingRoundStateEnum
import java.time.LocalDateTime
import java.time.ZoneOffset


interface TrainingRoundProgressReadModelProjectionUpdater {
    fun update(
        event: FeatureSchemaDefinedEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingJobCreatedEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingRoundParticipantsSelectedEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingRoundParticipantSelectionFailedEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingRoundStartedEvent,
        message: EventMessage
    )

    fun update(
        event: TrainingRoundStartFailedEvent,
        message: EventMessage
    )

    fun update(
        event: ParticipantExecutionPlanGeneratedEvent,
        message: EventMessage
    )

    fun update(
        event: ParticipantExecutionPlanDispatchedEvent,
        message: EventMessage
    )

    fun update(
        event: ModelUpdateSubmissionReceivedEvent,
        message: EventMessage
    )

    fun update(
        event: ModelUpdateSubmissionAcceptedEvent,
        message: EventMessage
    )

    fun update(
        event: ModelUpdateSubmissionRejectedEvent,
        message: EventMessage
    )

    fun update(
        event: PlainModelAggregationFailedEvent,
        message: EventMessage
    )

    fun update(
        event: SecureAggregationRequestedEvent,
        message: EventMessage
    )

    fun update(
        event: GlobalModelUpdatedEvent,
        message: EventMessage
    )

    fun update(
        event: GlobalModelEvaluationSubmittedEvent,
        message: EventMessage
    )

    fun update(
        event: GlobalModelEvaluationFailedEvent,
        message: EventMessage
    )

    fun update(
        event: GlobalModelEvaluationRetryRequestedEvent,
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

    fun update(
        event: TrainingRoundFailedEvent,
        message: EventMessage
    )
}

open class DefaultTrainingRoundProgressReadModelProjectionUpdater(
    private val repository: TrainingRoundProgressReadModelRepository
) : TrainingRoundProgressReadModelProjectionUpdater {
    open override fun update(
        event: FeatureSchemaDefinedEvent,
        message: EventMessage
    ) {
        // Skipped: FeatureSchemaDefinedEvent does not provide enough key fields to locate TrainingRoundProgressReadModelProjection.
    }

    @Transactional
    open override fun update(
        event: TrainingJobCreatedEvent,
        message: EventMessage
    ) {

        repository.findProjectionsByTrainingJobId(event.trainingJobId).forEach { entity ->
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            entity.trainingJobObjective = event.trainingJobObjective
            event.featureDomain?.let { entity.featureDomain = it }
            event.featureSchemaVersion?.let { entity.featureSchemaVersion = it }
            ProjectionMetadata.assign(entity, message)
            repository.save(entity)

        }
    }

    @Transactional
    open override fun update(
        event: TrainingRoundParticipantsSelectedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            entity.roundId = event.roundId
            entity.trainingJobObjective = event.trainingJobObjective
            event.featureDomain?.let { entity.featureDomain = it }
            event.featureSchemaVersion?.let { entity.featureSchemaVersion = it }
            entity.roundNumber = event.roundNumber
            entity.selectedOrganizationIds = event.selectedOrganizationIds
            entity.selectedParticipants = event.selectedParticipants
            entity.selectedOrganizationCount = event.selectedOrganizationCount
            entity.selectedRuntimeCount = event.selectedRuntimeCount
            entity.minimumNodesPerRound = event.minimumNodesPerRound
            entity.secureAggregationRequired = event.secureAggregationRequired
            entity.state = TrainingRoundStateEnum.ParticipantsSelected
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: TrainingRoundParticipantSelectionFailedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            entity.roundId = event.roundId
            entity.trainingJobObjective = event.trainingJobObjective
            event.featureDomain?.let { entity.featureDomain = it }
            event.featureSchemaVersion?.let { entity.featureSchemaVersion = it }
            entity.roundNumber = event.roundNumber
            entity.selectedOrganizationIds = event.selectedOrganizationIds
            entity.selectedParticipants = event.selectedParticipants
            entity.selectedOrganizationCount = event.selectedOrganizationCount
            entity.selectedRuntimeCount = event.selectedRuntimeCount
            entity.minimumNodesPerRound = event.minimumNodesPerRound
            entity.secureAggregationRequired = event.secureAggregationRequired
            entity.failureReason = event.failureReason
            entity.state = TrainingRoundStateEnum.Failed
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: TrainingRoundStartedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            entity.roundId = event.roundId
            entity.trainingJobObjective = event.trainingJobObjective
            event.featureDomain?.let { entity.featureDomain = it }
            event.featureSchemaVersion?.let { entity.featureSchemaVersion = it }
            entity.roundNumber = event.roundNumber
            entity.selectedOrganizationIds = event.selectedOrganizationIds
            entity.selectedParticipants = event.selectedParticipants
            entity.selectedOrganizationCount = event.selectedOrganizationCount
            entity.selectedRuntimeCount = event.selectedRuntimeCount
            entity.minimumNodesPerRound = event.minimumNodesPerRound
            entity.secureAggregationRequired = event.secureAggregationRequired
            entity.state = TrainingRoundStateEnum.Running
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: TrainingRoundStartFailedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            entity.roundId = event.roundId
            entity.trainingJobObjective = event.trainingJobObjective
            event.featureDomain?.let { entity.featureDomain = it }
            event.featureSchemaVersion?.let { entity.featureSchemaVersion = it }
            entity.roundNumber = event.roundNumber
            entity.selectedOrganizationIds = event.selectedOrganizationIds
            entity.selectedParticipants = event.selectedParticipants
            entity.selectedOrganizationCount = event.selectedOrganizationCount
            entity.selectedRuntimeCount = event.selectedRuntimeCount
            entity.minimumNodesPerRound = event.minimumNodesPerRound
            entity.secureAggregationRequired = event.secureAggregationRequired
            entity.failureReason = event.failureReason
            entity.state = TrainingRoundStateEnum.Failed
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: ParticipantExecutionPlanGeneratedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            entity.roundId = event.roundId
            entity.trainingJobObjective = event.trainingJobObjective
            entity.roundNumber = event.roundNumber
            entity.secureAggregationRequired = event.secureAggregationRequired
            entity.baseModelId = event.baseModelId
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: ParticipantExecutionPlanDispatchedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            entity.roundId = event.roundId
            entity.roundNumber = event.roundNumber
            entity.secureAggregationRequired = event.secureAggregationRequired
            entity.baseModelId = event.baseModelId
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: ModelUpdateSubmissionReceivedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            entity.roundId = event.roundId
            entity.secureAggregationRequired = event.secureAggregationRequired
            entity.artifactRefs = (entity.artifactRefs + event.artifactRef).distinct()
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: ModelUpdateSubmissionAcceptedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            entity.roundId = event.roundId
            entity.trainingJobObjective = event.trainingJobObjective
            entity.roundNumber = event.roundNumber
            entity.acceptedModelUpdateCount = event.acceptedModelUpdateCount
            entity.minimumNodesPerRound = event.minimumNodesPerRound
            entity.secureAggregationRequired = event.secureAggregationRequired
            entity.artifactRefs = (entity.artifactRefs + event.artifactRef).distinct()
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: ModelUpdateSubmissionRejectedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.roundId = event.roundId
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: PlainModelAggregationFailedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            entity.roundId = event.roundId
            entity.trainingJobObjective = event.trainingJobObjective
            entity.roundNumber = event.roundNumber
            entity.selectedRuntimeCount = event.selectedRuntimeCount
            entity.minimumNodesPerRound = event.minimumNodesPerRound
            entity.failureReason = event.failureReason
            entity.secureAggregationStatus = "Failed"
            entity.state = TrainingRoundStateEnum.Failed
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: SecureAggregationRequestedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            entity.roundId = event.roundId
            entity.trainingJobObjective = event.trainingJobObjective
            event.featureDomain?.let { entity.featureDomain = it }
            event.featureSchemaVersion?.let { entity.featureSchemaVersion = it }
            entity.roundNumber = event.roundNumber
            entity.selectedOrganizationIds = event.selectedOrganizationIds
            entity.selectedOrganizationCount = event.selectedOrganizationCount
            entity.selectedRuntimeCount = event.selectedRuntimeCount
            entity.minimumNodesPerRound = event.minimumNodesPerRound
            entity.secureAggregationRequired = event.secureAggregationRequired
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: GlobalModelUpdatedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            entity.roundId = event.roundId
            entity.trainingJobObjective = event.trainingJobObjective
            entity.roundNumber = event.roundNumber
            entity.aggregatedModelId = event.aggregatedModelId
            entity.state = TrainingRoundStateEnum.EvaluatingGlobalModel
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: GlobalModelEvaluationSubmittedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            entity.roundId = event.roundId
            entity.trainingJobObjective = event.trainingJobObjective
            entity.roundNumber = event.roundNumber
            entity.aggregatedModelId = event.aggregatedModelId
            entity.globalAccuracy = event.globalAccuracy
            event.globalFairnessScore?.let { entity.globalFairnessScore = it }
            entity.validationDatasetVersion = event.validationDatasetVersion
            entity.validationDatasetDigest = event.validationDatasetDigest
            entity.evaluatedSampleCount = event.evaluatedSampleCount
            event.evaluationTaskType?.let { entity.evaluationTaskType = it }
            event.evaluationMetrics?.let { entity.evaluationMetrics = it }
            event.truePositiveCount?.let { entity.truePositiveCount = it }
            event.trueNegativeCount?.let { entity.trueNegativeCount = it }
            event.falsePositiveCount?.let { entity.falsePositiveCount = it }
            event.falseNegativeCount?.let { entity.falseNegativeCount = it }
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: GlobalModelEvaluationFailedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.roundId = event.roundId
            entity.failureReason = event.failureReason
            entity.state = TrainingRoundStateEnum.Failed
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: GlobalModelEvaluationRetryRequestedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            entity.roundId = event.roundId
            entity.trainingJobObjective = event.trainingJobObjective
            entity.roundNumber = event.roundNumber
            entity.aggregatedModelId = event.aggregatedModelId
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: TrainingRoundCompletedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            entity.roundId = event.roundId
            entity.trainingJobObjective = event.trainingJobObjective
            entity.roundNumber = event.roundNumber
            entity.aggregatedModelId = event.aggregatedModelId
            entity.globalAccuracy = event.globalAccuracy
            entity.selectionMetric = event.selectionMetric
            event.bestScore?.let { entity.bestScore = it }
            event.bestIteration?.let { entity.bestIteration = it }
            event.bestEvaluationId?.let { entity.bestEvaluationId = it }
            event.bestModelId?.let { entity.bestModelId = it }
            event.bestCheckpointDigest?.let { entity.bestCheckpointDigest = it }
            event.bestAccuracy?.let { entity.bestAccuracy = it }
            entity.trainingStopped = event.trainingStopped
            entity.stopReason = event.stopReason
            entity.state = TrainingRoundStateEnum.Completed
            entity.completedAt = eventTime(message)
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: ParticipantExecutionStatusRecordedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.roundId = event.roundId
            entity.roundNumber = event.roundNumber
            event.failureReason?.let { entity.failureReason = it }
            entity.quorumStatus = "Recorded"
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: TrainingRoundFailedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(TrainingRoundProgressReadModelKey(trainingJobId = event.trainingJobId, roundId = event.roundId)) ?: TrainingRoundProgressReadModelProjection().apply {
                this.trainingJobId = event.trainingJobId
                this.roundId = event.roundId
        }
            entity.trainingJobId = event.trainingJobId
            entity.trainingRunConfigurationId = event.trainingRunConfigurationId
            entity.featureSchemaId = event.featureSchemaId
            entity.roundId = event.roundId
            entity.selectedRuntimeCount = event.selectedRuntimeCount
            entity.minimumNodesPerRound = event.minimumNodesPerRound
            entity.failureReason = event.failureReason
            entity.state = TrainingRoundStateEnum.Failed
            entity.failedAt = eventTime(message)
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    private fun eventTime(message: EventMessage): LocalDateTime =
        LocalDateTime.ofInstant(message.timestamp(), ZoneOffset.UTC)

}

@Configuration(proxyBeanMethods = false)
class TrainingRoundProgressReadModelProjectionUpdaterConfiguration {
    @Bean
    @ConditionalOnMissingBean(TrainingRoundProgressReadModelProjectionUpdater::class)
    fun defaultTrainingRoundProgressReadModelProjectionUpdater(
        repository: TrainingRoundProgressReadModelRepository
    ): TrainingRoundProgressReadModelProjectionUpdater =
        DefaultTrainingRoundProgressReadModelProjectionUpdater(repository)
}

@Namespace("readmodel-training-round-progress")
@Component
class TrainingRoundProgressReadModelProjector(
    private val updater: TrainingRoundProgressReadModelProjectionUpdater
) {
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
        event: TrainingRoundParticipantsSelectedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: TrainingRoundParticipantSelectionFailedEvent,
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
        event: TrainingRoundStartFailedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: ParticipantExecutionPlanGeneratedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: ParticipantExecutionPlanDispatchedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: ModelUpdateSubmissionReceivedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: ModelUpdateSubmissionAcceptedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: ModelUpdateSubmissionRejectedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: PlainModelAggregationFailedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: SecureAggregationRequestedEvent,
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

    @EventHandler
    fun on(
        event: GlobalModelEvaluationSubmittedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: GlobalModelEvaluationFailedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: GlobalModelEvaluationRetryRequestedEvent,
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

    @EventHandler
    fun on(
        event: TrainingRoundFailedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }
}
