package tech.medo.trainingorchestration.events

import org.axonframework.eventsourcing.annotation.EventTag
import org.axonframework.messaging.eventhandling.annotation.Event
import java.util.UUID;
import java.math.BigDecimal;



@Event
data class TrainingRunConfigurationUpdatedEvent(
    @EventTag(key = "trainingRunConfigurationId")
    val trainingRunConfigurationId: UUID,
    val configurationName: String,
    val federationId: UUID,
    val federationName: String?,
    val featureSchemaId: UUID,
    val featureDomain: String?,
    val featureSchemaVersion: String?,
    val initialModelId: UUID,
    val initialModelName: String?,
    val initialModelPlugin: String?,
    val initialModelVersion: String?,
    val initialModelArtifactUri: String,
    val initialModelRegistryRef: String,
    val initialModelFormat: String,
    val initialModelArtifactDigest: String,
    val initialModelSignatureUri: String?,
    val runtimeEngineProfileId: UUID,
    val runtimeEngineProfileName: String?,
    val runtimeEnginePluginProfile: String,
    val runtimeEngineImage: String,
    val runtimeEngineImageDigest: String?,
    val strategyName: String,
    val aggregationAlgorithm: String,
    val personalizationMode: String?,
    val personalizationScope: String?,
    val personalizedArtifactPolicy: String?,
    val personalizationMetric: String?,
    val minimumPersonalizationLift: BigDecimal?,
    val maxRounds: Int,
    val minimumNodesPerRound: Int,
    val roundTimeoutSeconds: Int,
    val nodeResponseTimeoutSeconds: Int,
    val localEpochs: Int,
    val batchSize: Int,
    val learningRate: BigDecimal,
    val optimizer: String,
    val lossFunction: String,
    val modelInputConfig: String?,
    val evaluationConfig: String?,
    val selectionMetric: String?,
    val targetScore: BigDecimal?,
    val patienceRounds: Int?,
    val gradientClippingNorm: BigDecimal?,
    val secureAggregationRequired: Boolean,
    val minimumAccuracy: BigDecimal,
    val minimumFairnessScore: BigDecimal?,
    val updateReason: String?
)
