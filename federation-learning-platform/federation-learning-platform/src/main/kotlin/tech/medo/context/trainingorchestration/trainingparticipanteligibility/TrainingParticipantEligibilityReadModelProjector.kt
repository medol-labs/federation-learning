package tech.medo.trainingorchestration.trainingparticipanteligibility

import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.axonframework.messaging.eventhandling.EventMessage
import org.axonframework.messaging.core.annotation.Namespace
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.shared.application.metadata.ProjectionMetadata


import tech.medo.trainingorchestration.events.TrainingJobSubmittedEvent
import tech.medo.trainingorchestration.events.TrainingRoundParticipantsSelectedEvent
import tech.medo.trainingorchestration.events.TrainingRoundParticipantSelectionFailedEvent



interface TrainingParticipantEligibilityReadModelProjectionUpdater {
    fun update(
        event: TrainingJobSubmittedEvent,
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
}

open class DefaultTrainingParticipantEligibilityReadModelProjectionUpdater(
    private val repository: TrainingParticipantEligibilityReadModelRepository
) : TrainingParticipantEligibilityReadModelProjectionUpdater {
    open override fun update(
        event: TrainingJobSubmittedEvent,
        message: EventMessage
    ) {
        // Skipped: TrainingJobSubmittedEvent does not provide enough key fields to locate TrainingParticipantEligibilityReadModelProjection.
    }

    open override fun update(
        event: TrainingRoundParticipantsSelectedEvent,
        message: EventMessage
    ) {
        // Skipped: TrainingRoundParticipantsSelectedEvent does not provide enough key fields to locate TrainingParticipantEligibilityReadModelProjection.
    }

    open override fun update(
        event: TrainingRoundParticipantSelectionFailedEvent,
        message: EventMessage
    ) {
        // Skipped: TrainingRoundParticipantSelectionFailedEvent does not provide enough key fields to locate TrainingParticipantEligibilityReadModelProjection.
    }

}

@Configuration(proxyBeanMethods = false)
class TrainingParticipantEligibilityReadModelProjectionUpdaterConfiguration {
    @Bean
    @ConditionalOnMissingBean(TrainingParticipantEligibilityReadModelProjectionUpdater::class)
    fun defaultTrainingParticipantEligibilityReadModelProjectionUpdater(
        repository: TrainingParticipantEligibilityReadModelRepository
    ): TrainingParticipantEligibilityReadModelProjectionUpdater =
        DefaultTrainingParticipantEligibilityReadModelProjectionUpdater(repository)
}

@Namespace("readmodel-training-participant-eligibility")
@Component
class TrainingParticipantEligibilityReadModelProjector(
    private val updater: TrainingParticipantEligibilityReadModelProjectionUpdater
) {
    @EventHandler
    fun on(
        event: TrainingJobSubmittedEvent,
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
}
