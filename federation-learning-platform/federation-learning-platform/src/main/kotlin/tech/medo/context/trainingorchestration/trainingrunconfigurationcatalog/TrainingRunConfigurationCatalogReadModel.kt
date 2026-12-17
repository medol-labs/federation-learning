package tech.medo.trainingorchestration.trainingrunconfigurationcatalog

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import tech.medo.shared.application.metadata.MetadataProjection
import java.util.UUID
import java.math.BigDecimal
import tech.medo.trainingorchestration.domain.states.TrainingRunConfigurationStateEnum
import java.time.LocalDateTime
import tech.jhipster.service.filter.BigDecimalFilter
import tech.jhipster.service.filter.BooleanFilter
import tech.jhipster.service.filter.Filter
import tech.jhipster.service.filter.IntegerFilter
import tech.jhipster.service.filter.RangeFilter
import tech.jhipster.service.filter.StringFilter


class TrainingRunConfigurationCatalogReadModelQuery

class TrainingRunConfigurationCatalogReadModelCriteria {
    var trainingRunConfigurationId: StringFilter? = null
    var configurationName: StringFilter? = null
    var federationId: StringFilter? = null
    var featureSchemaId: StringFilter? = null
    var initialModelId: StringFilter? = null
    var initialModelName: StringFilter? = null
    var initialModelPlugin: StringFilter? = null
    var initialModelVersion: StringFilter? = null
    var federationName: StringFilter? = null
    var featureDomain: StringFilter? = null
    var featureSchemaVersion: StringFilter? = null
    var initialModelArtifactUri: StringFilter? = null
    var initialModelRegistryRef: StringFilter? = null
    var initialModelFormat: StringFilter? = null
    var initialModelArtifactDigest: StringFilter? = null
    var initialModelSignatureUri: StringFilter? = null
    var runtimeEngineProfileId: StringFilter? = null
    var runtimeEngineProfileName: StringFilter? = null
    var runtimeEnginePluginProfile: StringFilter? = null
    var runtimeEngineImage: StringFilter? = null
    var runtimeEngineImageDigest: StringFilter? = null
    var strategyName: StringFilter? = null
    var aggregationAlgorithm: StringFilter? = null
    var personalizationMode: StringFilter? = null
    var personalizationScope: StringFilter? = null
    var personalizedArtifactPolicy: StringFilter? = null
    var personalizationMetric: StringFilter? = null
    var minimumPersonalizationLift: BigDecimalFilter? = null
    var maxRounds: IntegerFilter? = null
    var minimumNodesPerRound: IntegerFilter? = null
    var roundTimeoutSeconds: IntegerFilter? = null
    var nodeResponseTimeoutSeconds: IntegerFilter? = null
    var localEpochs: IntegerFilter? = null
    var batchSize: IntegerFilter? = null
    var learningRate: BigDecimalFilter? = null
    var optimizer: StringFilter? = null
    var lossFunction: StringFilter? = null
    var modelInputConfig: StringFilter? = null
    var evaluationConfig: StringFilter? = null
    var selectionMetric: StringFilter? = null
    var targetScore: BigDecimalFilter? = null
    var patienceRounds: IntegerFilter? = null
    var gradientClippingNorm: BigDecimalFilter? = null
    var secureAggregationRequired: BooleanFilter? = null
    var minimumAccuracy: BigDecimalFilter? = null
    var minimumFairnessScore: BigDecimalFilter? = null
    var updateReason: StringFilter? = null
    var lockedByTrainingJobId: StringFilter? = null
    var state: Filter<TrainingRunConfigurationStateEnum>? = null
    var projectionUpdatedAt: RangeFilter<LocalDateTime>? = null
}


class TrainingRunConfigurationCatalogReadModelProjection : MetadataProjection {
    var trainingRunConfigurationId: UUID? = null
    var configurationName: String? = null
    var federationId: UUID? = null
    var featureSchemaId: UUID? = null
    var initialModelId: UUID? = null
    var initialModelName: String? = null
    var initialModelPlugin: String? = null
    var initialModelVersion: String? = null
    var federationName: String? = null
    var featureDomain: String? = null
    var featureSchemaVersion: String? = null
    var initialModelArtifactUri: String? = null
    var initialModelRegistryRef: String? = null
    var initialModelFormat: String? = null
    var initialModelArtifactDigest: String? = null
    var initialModelSignatureUri: String? = null
    var runtimeEngineProfileId: UUID? = null
    var runtimeEngineProfileName: String? = null
    var runtimeEnginePluginProfile: String? = null
    var runtimeEngineImage: String? = null
    var runtimeEngineImageDigest: String? = null
    var strategyName: String? = null
    var aggregationAlgorithm: String? = null
    var personalizationMode: String? = null
    var personalizationScope: String? = null
    var personalizedArtifactPolicy: String? = null
    var personalizationMetric: String? = null
    var minimumPersonalizationLift: BigDecimal? = null
    var maxRounds: Int? = null
    var minimumNodesPerRound: Int? = null
    var roundTimeoutSeconds: Int? = null
    var nodeResponseTimeoutSeconds: Int? = null
    var localEpochs: Int? = null
    var batchSize: Int? = null
    var learningRate: BigDecimal? = null
    var optimizer: String? = null
    var lossFunction: String? = null
    var modelInputConfig: String? = null
    var evaluationConfig: String? = null
    var selectionMetric: String? = null
    var targetScore: BigDecimal? = null
    var patienceRounds: Int? = null
    var gradientClippingNorm: BigDecimal? = null
    var secureAggregationRequired: Boolean? = null
    var minimumAccuracy: BigDecimal? = null
    var minimumFairnessScore: BigDecimal? = null
    var updateReason: String? = null
    var lockedByTrainingJobId: UUID? = null
    var state: TrainingRunConfigurationStateEnum? = null
    var projectionUpdatedAt: LocalDateTime? = null
    var userId: String? = null
    var sessionId: String? = null
    var correlationId: String? = null
    var causationId: String? = null
    var traceId: String? = null
    var tenantId: String? = null

    override fun assignMetadata(metadata: tech.medo.shared.application.metadata.MetadataSnapshot, updateTimestamp: Boolean) {
        if (updateTimestamp) this.projectionUpdatedAt = metadata.projectionUpdatedAt
        this.userId = metadata.userId
        this.sessionId = metadata.sessionId
        this.correlationId = metadata.correlationId
        this.causationId = metadata.causationId
        this.traceId = metadata.traceId
        this.tenantId = metadata.tenantId
    }
}

fun TrainingRunConfigurationCatalogReadModelProjection.toReadModel(): TrainingRunConfigurationCatalogReadModel =
    TrainingRunConfigurationCatalogReadModel(
    trainingRunConfigurationId = trainingRunConfigurationId,
    configurationName = configurationName,
    federationId = federationId,
    featureSchemaId = featureSchemaId,
    initialModelId = initialModelId,
    initialModelName = initialModelName,
    initialModelPlugin = initialModelPlugin,
    initialModelVersion = initialModelVersion,
    federationName = federationName,
    featureDomain = featureDomain,
    featureSchemaVersion = featureSchemaVersion,
    initialModelArtifactUri = initialModelArtifactUri,
    initialModelRegistryRef = initialModelRegistryRef,
    initialModelFormat = initialModelFormat,
    initialModelArtifactDigest = initialModelArtifactDigest,
    initialModelSignatureUri = initialModelSignatureUri,
    runtimeEngineProfileId = runtimeEngineProfileId,
    runtimeEngineProfileName = runtimeEngineProfileName,
    runtimeEnginePluginProfile = runtimeEnginePluginProfile,
    runtimeEngineImage = runtimeEngineImage,
    runtimeEngineImageDigest = runtimeEngineImageDigest,
    strategyName = strategyName,
    aggregationAlgorithm = aggregationAlgorithm,
    personalizationMode = personalizationMode,
    personalizationScope = personalizationScope,
    personalizedArtifactPolicy = personalizedArtifactPolicy,
    personalizationMetric = personalizationMetric,
    minimumPersonalizationLift = minimumPersonalizationLift,
    maxRounds = maxRounds,
    minimumNodesPerRound = minimumNodesPerRound,
    roundTimeoutSeconds = roundTimeoutSeconds,
    nodeResponseTimeoutSeconds = nodeResponseTimeoutSeconds,
    localEpochs = localEpochs,
    batchSize = batchSize,
    learningRate = learningRate,
    optimizer = optimizer,
    lossFunction = lossFunction,
    modelInputConfig = modelInputConfig,
    evaluationConfig = evaluationConfig,
    selectionMetric = selectionMetric,
    targetScore = targetScore,
    patienceRounds = patienceRounds,
    gradientClippingNorm = gradientClippingNorm,
    secureAggregationRequired = secureAggregationRequired,
    minimumAccuracy = minimumAccuracy,
    minimumFairnessScore = minimumFairnessScore,
    updateReason = updateReason,
    lockedByTrainingJobId = lockedByTrainingJobId,
    state = state,
    projectionUpdatedAt = projectionUpdatedAt,
    userId = userId,
    sessionId = sessionId,
    correlationId = correlationId,
    causationId = causationId,
    traceId = traceId,
    tenantId = tenantId
    )

interface TrainingRunConfigurationCatalogReadModelRepository {
    fun findAll(pageable: Pageable): Page<TrainingRunConfigurationCatalogReadModel>
    fun findAllByCriteria(criteria: TrainingRunConfigurationCatalogReadModelCriteria?, pageable: Pageable): Page<TrainingRunConfigurationCatalogReadModel>
    fun findById(id: UUID): TrainingRunConfigurationCatalogReadModel?
    fun findByIdWithAccessPolicy(id: UUID): TrainingRunConfigurationCatalogReadModel?
    fun findProjectionById(id: UUID): TrainingRunConfigurationCatalogReadModelProjection?
    fun save(projection: TrainingRunConfigurationCatalogReadModelProjection)
}

data class TrainingRunConfigurationCatalogReadModel(
    val trainingRunConfigurationId: UUID?,
    val configurationName: String?,
    val federationId: UUID?,
    val featureSchemaId: UUID?,
    val initialModelId: UUID?,
    val initialModelName: String?,
    val initialModelPlugin: String?,
    val initialModelVersion: String?,
    val federationName: String?,
    val featureDomain: String?,
    val featureSchemaVersion: String?,
    val initialModelArtifactUri: String?,
    val initialModelRegistryRef: String?,
    val initialModelFormat: String?,
    val initialModelArtifactDigest: String?,
    val initialModelSignatureUri: String?,
    val runtimeEngineProfileId: UUID?,
    val runtimeEngineProfileName: String?,
    val runtimeEnginePluginProfile: String?,
    val runtimeEngineImage: String?,
    val runtimeEngineImageDigest: String?,
    val strategyName: String?,
    val aggregationAlgorithm: String?,
    val personalizationMode: String?,
    val personalizationScope: String?,
    val personalizedArtifactPolicy: String?,
    val personalizationMetric: String?,
    val minimumPersonalizationLift: BigDecimal?,
    val maxRounds: Int?,
    val minimumNodesPerRound: Int?,
    val roundTimeoutSeconds: Int?,
    val nodeResponseTimeoutSeconds: Int?,
    val localEpochs: Int?,
    val batchSize: Int?,
    val learningRate: BigDecimal?,
    val optimizer: String?,
    val lossFunction: String?,
    val modelInputConfig: String?,
    val evaluationConfig: String?,
    val selectionMetric: String?,
    val targetScore: BigDecimal?,
    val patienceRounds: Int?,
    val gradientClippingNorm: BigDecimal?,
    val secureAggregationRequired: Boolean?,
    val minimumAccuracy: BigDecimal?,
    val minimumFairnessScore: BigDecimal?,
    val updateReason: String?,
    val lockedByTrainingJobId: UUID?,
    val state: TrainingRunConfigurationStateEnum?,
    val projectionUpdatedAt: LocalDateTime? = null,
    val userId: String? = null,
    val sessionId: String? = null,
    val correlationId: String? = null,
    val causationId: String? = null,
    val traceId: String? = null,
    val tenantId: String? = null
)
