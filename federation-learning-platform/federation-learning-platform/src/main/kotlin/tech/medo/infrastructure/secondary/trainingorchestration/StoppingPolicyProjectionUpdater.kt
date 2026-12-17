package tech.medo.infrastructure.secondary.trainingorchestration

import org.axonframework.messaging.eventhandling.EventMessage
import tech.medo.trainingorchestration.events.TrainingRunConfigurationUpdatedEvent
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.DefaultTrainingRunConfigurationCatalogReadModelProjectionUpdater
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelRepository

abstract class StoppingPolicyProjectionUpdater(private val rows: TrainingRunConfigurationCatalogReadModelRepository) :
    DefaultTrainingRunConfigurationCatalogReadModelProjectionUpdater(rows) {
    override fun update(event: TrainingRunConfigurationUpdatedEvent, message: EventMessage) {
        super.update(event, message)
        // Clearing an optional limit must not retain the previous value.
        val row = checkNotNull(rows.findProjectionById(event.trainingRunConfigurationId))
        row.targetScore = event.targetScore
        row.patienceRounds = event.patienceRounds
        rows.save(row)
    }
}
