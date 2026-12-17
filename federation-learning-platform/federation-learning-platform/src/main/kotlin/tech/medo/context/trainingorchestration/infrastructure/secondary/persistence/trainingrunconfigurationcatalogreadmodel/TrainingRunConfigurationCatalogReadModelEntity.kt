package tech.medo.trainingorchestration.infrastructure.secondary.persistence.trainingrunconfigurationcatalogreadmodel

import jakarta.persistence.Entity
import jakarta.persistence.Column
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Table

import tech.medo.shared.application.metadata.MetadataProjection
import java.util.UUID
import java.math.BigDecimal
import tech.medo.trainingorchestration.domain.states.TrainingRunConfigurationStateEnum
import java.time.LocalDateTime

@Entity
@Table(name = "training_run_configuration_catalog")
class TrainingRunConfigurationCatalogReadModelEntity : MetadataProjection {
    @Id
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
    @Column(columnDefinition = "numeric")
    var minimumPersonalizationLift: BigDecimal? = null
    var maxRounds: Int? = null
    var minimumNodesPerRound: Int? = null
    var roundTimeoutSeconds: Int? = null
    var nodeResponseTimeoutSeconds: Int? = null
    var localEpochs: Int? = null
    var batchSize: Int? = null
    @Column(columnDefinition = "numeric")
    var learningRate: BigDecimal? = null
    var optimizer: String? = null
    var lossFunction: String? = null
    @Column(columnDefinition = "text")
    var modelInputConfig: String? = null
    @Column(columnDefinition = "text")
    var evaluationConfig: String? = null
    var selectionMetric: String? = null
    @Column(columnDefinition = "numeric")
    var targetScore: BigDecimal? = null
    var patienceRounds: Int? = null
    @Column(columnDefinition = "numeric")
    var gradientClippingNorm: BigDecimal? = null
    var secureAggregationRequired: Boolean? = null
    @Column(columnDefinition = "numeric")
    var minimumAccuracy: BigDecimal? = null
    @Column(columnDefinition = "numeric")
    var minimumFairnessScore: BigDecimal? = null
    @Column(columnDefinition = "text")
    var updateReason: String? = null
    var lockedByTrainingJobId: UUID? = null
    @Enumerated(EnumType.STRING)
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
