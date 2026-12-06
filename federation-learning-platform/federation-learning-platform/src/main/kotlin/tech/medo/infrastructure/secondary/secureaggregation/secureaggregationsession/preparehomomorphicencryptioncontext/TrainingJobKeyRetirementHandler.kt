package tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.preparehomomorphicencryptioncontext

import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component
import tech.medo.trainingorchestration.events.TrainingJobCanceledEvent
import tech.medo.trainingorchestration.events.TrainingJobCompletedEvent

@Component
@ConditionalOnProperty(name = ["secure-aggregation.paillier-enabled"], havingValue = "true")
class TrainingJobKeyRetirementHandler(private val custody: SessionCustodyClient) {
    @EventHandler
    fun on(event: TrainingJobCompletedEvent) = custody.retire(event.trainingJobId)

    @EventHandler
    fun on(event: TrainingJobCanceledEvent) = custody.retire(event.trainingJobId)
}
