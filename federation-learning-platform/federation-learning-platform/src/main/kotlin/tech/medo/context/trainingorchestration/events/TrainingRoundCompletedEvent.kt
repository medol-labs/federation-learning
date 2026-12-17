package tech.medo.trainingorchestration.events

import org.axonframework.eventsourcing.annotation.EventTag
import org.axonframework.messaging.eventhandling.annotation.Event
import java.util.UUID;
import java.math.BigDecimal;



@Event
data class TrainingRoundCompletedEvent(
    val trainingJobId: UUID,
    val federationId: UUID,
    val trainingRunConfigurationId: UUID,
    val trainingJobObjective: String,
    val featureSchemaId: UUID,
    @EventTag(key = "roundId")
    val roundId: UUID,
    val nextRoundId: UUID,
    val roundNumber: Int,
    val maxRounds: Int,
    val minimumAccuracy: BigDecimal,
    val aggregatedModelId: UUID,
    val modelPlugin: String,
    val aggregatedModelArtifactUri: String,
    val aggregatedModelRegistryRef: String,
    val modelFormat: String,
    val modelArtifactDigest: String,
    val aggregatedModelSignatureUri: String?,
    val globalAccuracy: BigDecimal,
    val trainingStopped: Boolean,
    val stopReason: String,
    val selectionMetric: String,
    val bestScore: BigDecimal?,
    val bestIteration: Int?,
    val bestEvaluationId: UUID?,
    val bestModelId: UUID?,
    val bestCheckpointDigest: String?,
    val bestAccuracy: BigDecimal?
)
