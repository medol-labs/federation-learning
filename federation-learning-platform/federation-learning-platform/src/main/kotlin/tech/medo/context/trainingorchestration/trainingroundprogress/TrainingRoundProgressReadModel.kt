package tech.medo.trainingorchestration.trainingroundprogress

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import tech.medo.shared.application.metadata.MetadataProjection
import java.util.UUID
import tech.medo.trainingorchestration.domain.states.TrainingRoundStateEnum
import tech.medo.trainingorchestration.domain.types.TrainingRoundParticipant
import java.time.LocalDateTime
import org.springframework.format.annotation.DateTimeFormat
import com.fasterxml.jackson.annotation.JsonFormat
import java.math.BigDecimal
import tech.medo.trainingorchestration.domain.types.GlobalEvaluationMetrics
import tech.jhipster.service.filter.BigDecimalFilter
import tech.jhipster.service.filter.BooleanFilter
import tech.jhipster.service.filter.Filter
import tech.jhipster.service.filter.IntegerFilter
import tech.jhipster.service.filter.RangeFilter
import tech.jhipster.service.filter.StringFilter


data class TrainingRoundProgressReadModelKey(
    var trainingJobId: UUID? = null,
    var roundId: UUID? = null
) : java.io.Serializable

class TrainingRoundProgressReadModelQuery

class TrainingRoundProgressReadModelCriteria {
    var trainingJobId: StringFilter? = null
    var trainingRunConfigurationId: StringFilter? = null
    var featureSchemaId: StringFilter? = null
    var roundId: StringFilter? = null
    var trainingJobObjective: StringFilter? = null
    var featureDomain: StringFilter? = null
    var featureSchemaVersion: StringFilter? = null
    var roundNumber: IntegerFilter? = null
    var state: Filter<TrainingRoundStateEnum>? = null
    var selectedOrganizationCount: IntegerFilter? = null
    var selectedRuntimeCount: IntegerFilter? = null
    var targetRuntimeCount: IntegerFilter? = null
    var executionPlanDispatchedCount: IntegerFilter? = null
    var roundExecutionStartedCount: IntegerFilter? = null
    var submittedModelUpdateCount: IntegerFilter? = null
    var rejectedUpdateCount: IntegerFilter? = null
    var acceptedModelUpdateCount: IntegerFilter? = null
    var acceptedUpdateCount: IntegerFilter? = null
    var pendingUpdateCount: IntegerFilter? = null
    var failedRoundExecutionCount: IntegerFilter? = null
    var completedRoundExecutionCount: IntegerFilter? = null
    var retriedRoundExecutionCount: IntegerFilter? = null
    var failedRoundExecutionRetryCount: IntegerFilter? = null
    var quorumMet: BooleanFilter? = null
    var quorumStatus: StringFilter? = null
    var minimumNodesPerRound: IntegerFilter? = null
    var aggregationReady: BooleanFilter? = null
    var secureAggregationRequired: BooleanFilter? = null
    var secureAggregationStatus: StringFilter? = null
    var evaluationComplete: BooleanFilter? = null
    var progressPercent: IntegerFilter? = null
    var currentPhase: StringFilter? = null
    var nextAction: StringFilter? = null
    var blockedReason: StringFilter? = null
    var delayedReason: StringFilter? = null
    var roundStartedAt: RangeFilter<LocalDateTime>? = null
    var contributionDeadlineAt: RangeFilter<LocalDateTime>? = null
    var aggregationStartedAt: RangeFilter<LocalDateTime>? = null
    var evaluationSubmittedAt: RangeFilter<LocalDateTime>? = null
    var completedAt: RangeFilter<LocalDateTime>? = null
    var failedAt: RangeFilter<LocalDateTime>? = null
    var baseModelId: StringFilter? = null
    var aggregatedModelId: StringFilter? = null
    var globalAccuracy: BigDecimalFilter? = null
    var globalFairnessScore: BigDecimalFilter? = null
    var validationDatasetVersion: StringFilter? = null
    var validationDatasetDigest: StringFilter? = null
    var evaluatedSampleCount: IntegerFilter? = null
    var evaluationTaskType: StringFilter? = null
    var selectionMetric: StringFilter? = null
    var bestScore: BigDecimalFilter? = null
    var bestIteration: IntegerFilter? = null
    var bestEvaluationId: StringFilter? = null
    var bestModelId: StringFilter? = null
    var bestCheckpointDigest: StringFilter? = null
    var bestAccuracy: BigDecimalFilter? = null
    var trainingStopped: BooleanFilter? = null
    var stopReason: StringFilter? = null
    var truePositiveCount: IntegerFilter? = null
    var trueNegativeCount: IntegerFilter? = null
    var falsePositiveCount: IntegerFilter? = null
    var falseNegativeCount: IntegerFilter? = null
    var failureReason: StringFilter? = null
    var projectionUpdatedAt: RangeFilter<LocalDateTime>? = null
}


class TrainingRoundProgressReadModelProjection : MetadataProjection {
    var trainingJobId: UUID? = null
    var trainingRunConfigurationId: UUID? = null
    var featureSchemaId: UUID? = null
    var roundId: UUID? = null
    var trainingJobObjective: String? = null
    var featureDomain: String? = null
    var featureSchemaVersion: String? = null
    var roundNumber: Int? = null
    var state: TrainingRoundStateEnum? = null
    var selectedOrganizationIds: List<UUID> = emptyList()
    var selectedParticipants: List<TrainingRoundParticipant> = emptyList()
    var selectedOrganizationCount: Int? = null
    var selectedRuntimeCount: Int? = null
    var targetRuntimeCount: Int? = null
    var executionPlanDispatchedCount: Int? = null
    var roundExecutionStartedCount: Int? = null
    var submittedModelUpdateCount: Int? = null
    var rejectedUpdateCount: Int? = null
    var acceptedModelUpdateCount: Int? = null
    var acceptedUpdateCount: Int? = null
    var pendingUpdateCount: Int? = null
    var failedRoundExecutionCount: Int? = null
    var completedRoundExecutionCount: Int? = null
    var retriedRoundExecutionCount: Int? = null
    var failedRoundExecutionRetryCount: Int? = null
    var quorumMet: Boolean? = null
    var quorumStatus: String? = null
    var minimumNodesPerRound: Int? = null
    var aggregationReady: Boolean? = null
    var secureAggregationRequired: Boolean? = null
    var secureAggregationStatus: String? = null
    var evaluationComplete: Boolean? = null
    var progressPercent: Int? = null
    var currentPhase: String? = null
    var nextAction: String? = null
    var blockedReason: String? = null
    var delayedReason: String? = null
    var roundStartedAt: LocalDateTime? = null
    var contributionDeadlineAt: LocalDateTime? = null
    var aggregationStartedAt: LocalDateTime? = null
    var evaluationSubmittedAt: LocalDateTime? = null
    var completedAt: LocalDateTime? = null
    var failedAt: LocalDateTime? = null
    var baseModelId: UUID? = null
    var artifactRefs: List<String> = emptyList()
    var rejectedUpdateReasons: List<String> = emptyList()
    var aggregatedModelId: UUID? = null
    var globalAccuracy: BigDecimal? = null
    var globalFairnessScore: BigDecimal? = null
    var validationDatasetVersion: String? = null
    var validationDatasetDigest: String? = null
    var evaluatedSampleCount: Int? = null
    var evaluationTaskType: String? = null
    var evaluationMetrics: GlobalEvaluationMetrics? = null
    var selectionMetric: String? = null
    var bestScore: BigDecimal? = null
    var bestIteration: Int? = null
    var bestEvaluationId: UUID? = null
    var bestModelId: UUID? = null
    var bestCheckpointDigest: String? = null
    var bestAccuracy: BigDecimal? = null
    var trainingStopped: Boolean? = null
    var stopReason: String? = null
    var truePositiveCount: Int? = null
    var trueNegativeCount: Int? = null
    var falsePositiveCount: Int? = null
    var falseNegativeCount: Int? = null
    var failureReason: String? = null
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

fun TrainingRoundProgressReadModelProjection.toReadModel(): TrainingRoundProgressReadModel =
    TrainingRoundProgressReadModel(
    trainingJobId = trainingJobId,
    trainingRunConfigurationId = trainingRunConfigurationId,
    featureSchemaId = featureSchemaId,
    roundId = roundId,
    trainingJobObjective = trainingJobObjective,
    featureDomain = featureDomain,
    featureSchemaVersion = featureSchemaVersion,
    roundNumber = roundNumber,
    state = state,
    selectedOrganizationIds = selectedOrganizationIds,
    selectedParticipants = selectedParticipants,
    selectedOrganizationCount = selectedOrganizationCount,
    selectedRuntimeCount = selectedRuntimeCount,
    targetRuntimeCount = targetRuntimeCount,
    executionPlanDispatchedCount = executionPlanDispatchedCount,
    roundExecutionStartedCount = roundExecutionStartedCount,
    submittedModelUpdateCount = submittedModelUpdateCount,
    rejectedUpdateCount = rejectedUpdateCount,
    acceptedModelUpdateCount = acceptedModelUpdateCount,
    acceptedUpdateCount = acceptedUpdateCount,
    pendingUpdateCount = pendingUpdateCount,
    failedRoundExecutionCount = failedRoundExecutionCount,
    completedRoundExecutionCount = completedRoundExecutionCount,
    retriedRoundExecutionCount = retriedRoundExecutionCount,
    failedRoundExecutionRetryCount = failedRoundExecutionRetryCount,
    quorumMet = quorumMet,
    quorumStatus = quorumStatus,
    minimumNodesPerRound = minimumNodesPerRound,
    aggregationReady = aggregationReady,
    secureAggregationRequired = secureAggregationRequired,
    secureAggregationStatus = secureAggregationStatus,
    evaluationComplete = evaluationComplete,
    progressPercent = progressPercent,
    currentPhase = currentPhase,
    nextAction = nextAction,
    blockedReason = blockedReason,
    delayedReason = delayedReason,
    roundStartedAt = roundStartedAt,
    contributionDeadlineAt = contributionDeadlineAt,
    aggregationStartedAt = aggregationStartedAt,
    evaluationSubmittedAt = evaluationSubmittedAt,
    completedAt = completedAt,
    failedAt = failedAt,
    baseModelId = baseModelId,
    artifactRefs = artifactRefs,
    rejectedUpdateReasons = rejectedUpdateReasons,
    aggregatedModelId = aggregatedModelId,
    globalAccuracy = globalAccuracy,
    globalFairnessScore = globalFairnessScore,
    validationDatasetVersion = validationDatasetVersion,
    validationDatasetDigest = validationDatasetDigest,
    evaluatedSampleCount = evaluatedSampleCount,
    evaluationTaskType = evaluationTaskType,
    evaluationMetrics = evaluationMetrics,
    selectionMetric = selectionMetric,
    bestScore = bestScore,
    bestIteration = bestIteration,
    bestEvaluationId = bestEvaluationId,
    bestModelId = bestModelId,
    bestCheckpointDigest = bestCheckpointDigest,
    bestAccuracy = bestAccuracy,
    trainingStopped = trainingStopped,
    stopReason = stopReason,
    truePositiveCount = truePositiveCount,
    trueNegativeCount = trueNegativeCount,
    falsePositiveCount = falsePositiveCount,
    falseNegativeCount = falseNegativeCount,
    failureReason = failureReason,
    projectionUpdatedAt = projectionUpdatedAt,
    userId = userId,
    sessionId = sessionId,
    correlationId = correlationId,
    causationId = causationId,
    traceId = traceId,
    tenantId = tenantId
    )

interface TrainingRoundProgressReadModelRepository {
    fun findAll(pageable: Pageable): Page<TrainingRoundProgressReadModel>
    fun findAllByCriteria(criteria: TrainingRoundProgressReadModelCriteria?, pageable: Pageable): Page<TrainingRoundProgressReadModel>
    fun findById(id: TrainingRoundProgressReadModelKey): TrainingRoundProgressReadModel?
    fun findByIdWithAccessPolicy(id: TrainingRoundProgressReadModelKey): TrainingRoundProgressReadModel?
    fun findProjectionById(id: TrainingRoundProgressReadModelKey): TrainingRoundProgressReadModelProjection?
    fun findProjectionsByTrainingJobId(trainingJobId: UUID): List<TrainingRoundProgressReadModelProjection>
    fun findProjectionsByRoundId(roundId: UUID): List<TrainingRoundProgressReadModelProjection>
    fun save(projection: TrainingRoundProgressReadModelProjection)
}

data class TrainingRoundProgressReadModel(
    val trainingJobId: UUID?,
    val trainingRunConfigurationId: UUID?,
    val featureSchemaId: UUID?,
    val roundId: UUID?,
    val trainingJobObjective: String?,
    val featureDomain: String?,
    val featureSchemaVersion: String?,
    val roundNumber: Int?,
    val state: TrainingRoundStateEnum?,
    val selectedOrganizationIds: List<UUID>,
    val selectedParticipants: List<TrainingRoundParticipant>,
    val selectedOrganizationCount: Int?,
    val selectedRuntimeCount: Int?,
    val targetRuntimeCount: Int?,
    val executionPlanDispatchedCount: Int?,
    val roundExecutionStartedCount: Int?,
    val submittedModelUpdateCount: Int?,
    val rejectedUpdateCount: Int?,
    val acceptedModelUpdateCount: Int?,
    val acceptedUpdateCount: Int?,
    val pendingUpdateCount: Int?,
    val failedRoundExecutionCount: Int?,
    val completedRoundExecutionCount: Int?,
    val retriedRoundExecutionCount: Int?,
    val failedRoundExecutionRetryCount: Int?,
    val quorumMet: Boolean?,
    val quorumStatus: String?,
    val minimumNodesPerRound: Int?,
    val aggregationReady: Boolean?,
    val secureAggregationRequired: Boolean?,
    val secureAggregationStatus: String?,
    val evaluationComplete: Boolean?,
    val progressPercent: Int?,
    val currentPhase: String?,
    val nextAction: String?,
    val blockedReason: String?,
    val delayedReason: String?,
    val roundStartedAt: LocalDateTime?,
    val contributionDeadlineAt: LocalDateTime?,
    val aggregationStartedAt: LocalDateTime?,
    val evaluationSubmittedAt: LocalDateTime?,
    val completedAt: LocalDateTime?,
    val failedAt: LocalDateTime?,
    val baseModelId: UUID?,
    val artifactRefs: List<String>,
    val rejectedUpdateReasons: List<String>,
    val aggregatedModelId: UUID?,
    val globalAccuracy: BigDecimal?,
    val globalFairnessScore: BigDecimal?,
    val validationDatasetVersion: String?,
    val validationDatasetDigest: String?,
    val evaluatedSampleCount: Int?,
    val evaluationTaskType: String?,
    val evaluationMetrics: GlobalEvaluationMetrics?,
    val selectionMetric: String?,
    val bestScore: BigDecimal?,
    val bestIteration: Int?,
    val bestEvaluationId: UUID?,
    val bestModelId: UUID?,
    val bestCheckpointDigest: String?,
    val bestAccuracy: BigDecimal?,
    val trainingStopped: Boolean?,
    val stopReason: String?,
    val truePositiveCount: Int?,
    val trueNegativeCount: Int?,
    val falsePositiveCount: Int?,
    val falseNegativeCount: Int?,
    val failureReason: String?,
    val projectionUpdatedAt: LocalDateTime? = null,
    val userId: String? = null,
    val sessionId: String? = null,
    val correlationId: String? = null,
    val causationId: String? = null,
    val traceId: String? = null,
    val tenantId: String? = null
)
