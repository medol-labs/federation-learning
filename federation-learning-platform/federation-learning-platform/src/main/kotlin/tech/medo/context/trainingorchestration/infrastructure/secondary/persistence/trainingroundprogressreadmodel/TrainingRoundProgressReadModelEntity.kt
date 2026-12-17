package tech.medo.trainingorchestration.infrastructure.secondary.persistence.trainingroundprogressreadmodel

import jakarta.persistence.Entity
import jakarta.persistence.Column
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Table

import tech.medo.shared.application.metadata.MetadataProjection
import tech.medo.trainingorchestration.trainingroundprogress.TrainingRoundProgressReadModelKey
import java.util.UUID
import tech.medo.trainingorchestration.domain.states.TrainingRoundStateEnum
import java.time.LocalDateTime
import org.springframework.format.annotation.DateTimeFormat
import com.fasterxml.jackson.annotation.JsonFormat
import java.math.BigDecimal

@IdClass(TrainingRoundProgressReadModelKey::class)
@Entity
@Table(name = "training_round_progress")
class TrainingRoundProgressReadModelEntity : MetadataProjection {
    @Id
    var trainingJobId: UUID? = null
    var trainingRunConfigurationId: UUID? = null
    var featureSchemaId: UUID? = null
    @Id
    var roundId: UUID? = null
    var trainingJobObjective: String? = null
    var featureDomain: String? = null
    var featureSchemaVersion: String? = null
    var roundNumber: Int? = null
    @Enumerated(EnumType.STRING)
    var state: TrainingRoundStateEnum? = null
    @Column(columnDefinition = "text")
    var selectedOrganizationIds: String? = null
    @Column(columnDefinition = "text")
    var selectedParticipants: String? = null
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
    @Column(columnDefinition = "text")
    var blockedReason: String? = null
    @Column(columnDefinition = "text")
    var delayedReason: String? = null
    var roundStartedAt: LocalDateTime? = null
    var contributionDeadlineAt: LocalDateTime? = null
    var aggregationStartedAt: LocalDateTime? = null
    var evaluationSubmittedAt: LocalDateTime? = null
    var completedAt: LocalDateTime? = null
    var failedAt: LocalDateTime? = null
    var baseModelId: UUID? = null
    @Column(columnDefinition = "text")
    var artifactRefs: String? = null
    @Column(columnDefinition = "text")
    var rejectedUpdateReasons: String? = null
    var aggregatedModelId: UUID? = null
    @Column(columnDefinition = "numeric")
    var globalAccuracy: BigDecimal? = null
    @Column(columnDefinition = "numeric")
    var globalFairnessScore: BigDecimal? = null
    var validationDatasetVersion: String? = null
    var validationDatasetDigest: String? = null
    var evaluatedSampleCount: Int? = null
    var evaluationTaskType: String? = null
    @Column(columnDefinition = "text")
    var evaluationMetrics: String? = null
    var selectionMetric: String? = null
    @Column(columnDefinition = "numeric")
    var bestScore: BigDecimal? = null
    var bestIteration: Int? = null
    var bestEvaluationId: UUID? = null
    var bestModelId: UUID? = null
    var bestCheckpointDigest: String? = null
    @Column(columnDefinition = "numeric")
    var bestAccuracy: BigDecimal? = null
    var trainingStopped: Boolean? = null
    @Column(columnDefinition = "text")
    var stopReason: String? = null
    var truePositiveCount: Int? = null
    var trueNegativeCount: Int? = null
    var falsePositiveCount: Int? = null
    var falseNegativeCount: Int? = null
    @Column(columnDefinition = "text")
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
