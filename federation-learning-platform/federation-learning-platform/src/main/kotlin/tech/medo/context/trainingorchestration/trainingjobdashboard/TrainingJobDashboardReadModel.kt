package tech.medo.trainingorchestration.trainingjobdashboard

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import tech.medo.shared.application.metadata.MetadataProjection
import java.util.UUID
import tech.medo.trainingorchestration.domain.states.TrainingJobStateEnum
import java.math.BigDecimal
import java.time.LocalDateTime
import tech.jhipster.service.filter.BigDecimalFilter
import tech.jhipster.service.filter.BooleanFilter
import tech.jhipster.service.filter.Filter
import tech.jhipster.service.filter.IntegerFilter
import tech.jhipster.service.filter.RangeFilter
import tech.jhipster.service.filter.StringFilter


class TrainingJobDashboardReadModelQuery

class TrainingJobDashboardReadModelCriteria {
    var trainingJobId: StringFilter? = null
    var federationId: StringFilter? = null
    var trainingRunConfigurationId: StringFilter? = null
    var featureSchemaId: StringFilter? = null
    var federationName: StringFilter? = null
    var featureDomain: StringFilter? = null
    var featureSchemaVersion: StringFilter? = null
    var objective: StringFilter? = null
    var strategyName: StringFilter? = null
    var aggregationAlgorithm: StringFilter? = null
    var personalizationMode: StringFilter? = null
    var personalizationScope: StringFilter? = null
    var personalizedArtifactPolicy: StringFilter? = null
    var secureAggregationRequired: BooleanFilter? = null
    var state: Filter<TrainingJobStateEnum>? = null
    var workflowStage: StringFilter? = null
    var workflowStep: IntegerFilter? = null
    var nextAction: StringFilter? = null
    var blockedReason: StringFilter? = null
    var canSubmit: BooleanFilter? = null
    var canStartRound: BooleanFilter? = null
    var canPause: BooleanFilter? = null
    var canResume: BooleanFilter? = null
    var canCancel: BooleanFilter? = null
    var canComplete: BooleanFilter? = null
    var currentRoundNumber: IntegerFilter? = null
    var startedRuntimeCount: IntegerFilter? = null
    var minimumNodesPerRound: IntegerFilter? = null
    var maxRounds: IntegerFilter? = null
    var roundProgressPercent: IntegerFilter? = null
    var globalAccuracy: BigDecimalFilter? = null
    var finalModelId: StringFilter? = null
    var bestIteration: IntegerFilter? = null
    var selectionMetric: StringFilter? = null
    var bestScore: BigDecimalFilter? = null
    var personalizedModelCount: IntegerFilter? = null
    var meanPersonalizedAccuracy: BigDecimalFilter? = null
    var worstPersonalizedAccuracy: BigDecimalFilter? = null
    var meanPersonalizationLift: BigDecimalFilter? = null
    var stopReason: StringFilter? = null
    var projectionUpdatedAt: RangeFilter<LocalDateTime>? = null
}


class TrainingJobDashboardReadModelProjection : MetadataProjection {
    var trainingJobId: UUID? = null
    var federationId: UUID? = null
    var trainingRunConfigurationId: UUID? = null
    var featureSchemaId: UUID? = null
    var federationName: String? = null
    var featureDomain: String? = null
    var featureSchemaVersion: String? = null
    var objective: String? = null
    var strategyName: String? = null
    var aggregationAlgorithm: String? = null
    var personalizationMode: String? = null
    var personalizationScope: String? = null
    var personalizedArtifactPolicy: String? = null
    var secureAggregationRequired: Boolean? = null
    var state: TrainingJobStateEnum? = null
    var workflowStage: String? = null
    var workflowStep: Int? = null
    var nextAction: String? = null
    var availableActions: List<String> = emptyList()
    var blockedReason: String? = null
    var canSubmit: Boolean? = null
    var canStartRound: Boolean? = null
    var canPause: Boolean? = null
    var canResume: Boolean? = null
    var canCancel: Boolean? = null
    var canComplete: Boolean? = null
    var currentRoundNumber: Int? = null
    var startedRuntimeCount: Int? = null
    var minimumNodesPerRound: Int? = null
    var maxRounds: Int? = null
    var roundProgressPercent: Int? = null
    var globalAccuracy: BigDecimal? = null
    var finalModelId: UUID? = null
    var bestIteration: Int? = null
    var selectionMetric: String? = null
    var bestScore: BigDecimal? = null
    var personalizedModelCount: Int? = null
    var meanPersonalizedAccuracy: BigDecimal? = null
    var worstPersonalizedAccuracy: BigDecimal? = null
    var meanPersonalizationLift: BigDecimal? = null
    var stopReason: String? = null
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

fun TrainingJobDashboardReadModelProjection.toReadModel(): TrainingJobDashboardReadModel =
    TrainingJobDashboardReadModel(
    trainingJobId = trainingJobId,
    federationId = federationId,
    trainingRunConfigurationId = trainingRunConfigurationId,
    featureSchemaId = featureSchemaId,
    federationName = federationName,
    featureDomain = featureDomain,
    featureSchemaVersion = featureSchemaVersion,
    objective = objective,
    strategyName = strategyName,
    aggregationAlgorithm = aggregationAlgorithm,
    personalizationMode = personalizationMode,
    personalizationScope = personalizationScope,
    personalizedArtifactPolicy = personalizedArtifactPolicy,
    secureAggregationRequired = secureAggregationRequired,
    state = state,
    workflowStage = workflowStage,
    workflowStep = workflowStep,
    nextAction = nextAction,
    availableActions = availableActions,
    blockedReason = blockedReason,
    canSubmit = canSubmit,
    canStartRound = canStartRound,
    canPause = canPause,
    canResume = canResume,
    canCancel = canCancel,
    canComplete = canComplete,
    currentRoundNumber = currentRoundNumber,
    startedRuntimeCount = startedRuntimeCount,
    minimumNodesPerRound = minimumNodesPerRound,
    maxRounds = maxRounds,
    roundProgressPercent = roundProgressPercent,
    globalAccuracy = globalAccuracy,
    finalModelId = finalModelId,
    bestIteration = bestIteration,
    selectionMetric = selectionMetric,
    bestScore = bestScore,
    personalizedModelCount = personalizedModelCount,
    meanPersonalizedAccuracy = meanPersonalizedAccuracy,
    worstPersonalizedAccuracy = worstPersonalizedAccuracy,
    meanPersonalizationLift = meanPersonalizationLift,
    stopReason = stopReason,
    projectionUpdatedAt = projectionUpdatedAt,
    userId = userId,
    sessionId = sessionId,
    correlationId = correlationId,
    causationId = causationId,
    traceId = traceId,
    tenantId = tenantId
    )

interface TrainingJobDashboardReadModelRepository {
    fun findAll(pageable: Pageable): Page<TrainingJobDashboardReadModel>
    fun findAllByCriteria(criteria: TrainingJobDashboardReadModelCriteria?, pageable: Pageable): Page<TrainingJobDashboardReadModel>
    fun findById(id: UUID): TrainingJobDashboardReadModel?
    fun findByIdWithAccessPolicy(id: UUID): TrainingJobDashboardReadModel?
    fun findProjectionById(id: UUID): TrainingJobDashboardReadModelProjection?
    fun save(projection: TrainingJobDashboardReadModelProjection)
}

data class TrainingJobDashboardReadModel(
    val trainingJobId: UUID?,
    val federationId: UUID?,
    val trainingRunConfigurationId: UUID?,
    val featureSchemaId: UUID?,
    val federationName: String?,
    val featureDomain: String?,
    val featureSchemaVersion: String?,
    val objective: String?,
    val strategyName: String?,
    val aggregationAlgorithm: String?,
    val personalizationMode: String?,
    val personalizationScope: String?,
    val personalizedArtifactPolicy: String?,
    val secureAggregationRequired: Boolean?,
    val state: TrainingJobStateEnum?,
    val workflowStage: String?,
    val workflowStep: Int?,
    val nextAction: String?,
    val availableActions: List<String>,
    val blockedReason: String?,
    val canSubmit: Boolean?,
    val canStartRound: Boolean?,
    val canPause: Boolean?,
    val canResume: Boolean?,
    val canCancel: Boolean?,
    val canComplete: Boolean?,
    val currentRoundNumber: Int?,
    val startedRuntimeCount: Int?,
    val minimumNodesPerRound: Int?,
    val maxRounds: Int?,
    val roundProgressPercent: Int?,
    val globalAccuracy: BigDecimal?,
    val finalModelId: UUID?,
    val bestIteration: Int?,
    val selectionMetric: String?,
    val bestScore: BigDecimal?,
    val personalizedModelCount: Int?,
    val meanPersonalizedAccuracy: BigDecimal?,
    val worstPersonalizedAccuracy: BigDecimal?,
    val meanPersonalizationLift: BigDecimal?,
    val stopReason: String?,
    val projectionUpdatedAt: LocalDateTime? = null,
    val userId: String? = null,
    val sessionId: String? = null,
    val correlationId: String? = null,
    val causationId: String? = null,
    val traceId: String? = null,
    val tenantId: String? = null
)
