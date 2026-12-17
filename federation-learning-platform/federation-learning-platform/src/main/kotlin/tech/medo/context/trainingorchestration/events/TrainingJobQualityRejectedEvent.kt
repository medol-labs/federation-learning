package tech.medo.trainingorchestration.events

import org.axonframework.eventsourcing.annotation.EventTag
import org.axonframework.messaging.eventhandling.annotation.Event
import java.util.UUID;



@Event
data class TrainingJobQualityRejectedEvent(
    @EventTag(key = "trainingJobId")
    val trainingJobId: UUID,
    val roundId: UUID,
    val stopReason: String,
    val blockedReason: String
)
