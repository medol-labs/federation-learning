package tech.medo.trainingorchestration.events

import org.axonframework.eventsourcing.annotation.EventTag
import org.axonframework.messaging.eventhandling.annotation.Event
import java.util.UUID;



@Event
data class GlobalModelEvaluationFailedEvent(
    val trainingJobId: UUID,
    @EventTag(key = "roundId")
    val roundId: UUID,
    val evaluationFailures: Int,
    val evaluationRetryAllowed: Boolean,
    val failureReason: String
)
