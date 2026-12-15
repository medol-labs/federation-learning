package tech.medo.trainingorchestration.trainingparticipanteligibility

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import tech.medo.shared.application.metadata.MetadataProjection
import java.util.UUID
import java.math.BigDecimal
import java.time.LocalDateTime
import tech.jhipster.service.filter.BigDecimalFilter
import tech.jhipster.service.filter.BooleanFilter
import tech.jhipster.service.filter.IntegerFilter
import tech.jhipster.service.filter.RangeFilter
import tech.jhipster.service.filter.StringFilter


class TrainingParticipantEligibilityReadModelQuery

class TrainingParticipantEligibilityReadModelCriteria {
    var eligibilityId: StringFilter? = null
    var trainingJobId: StringFilter? = null
    var federationId: StringFilter? = null
    var organizationId: StringFilter? = null
    var runtimeId: StringFilter? = null
    var featureSchemaId: StringFilter? = null
    var federationName: StringFilter? = null
    var organizationName: StringFilter? = null
    var featureDomain: StringFilter? = null
    var featureSchemaVersion: StringFilter? = null
    var participantStatus: StringFilter? = null
    var readinessStatus: StringFilter? = null
    var readinessStage: StringFilter? = null
    var eligibilityScore: IntegerFilter? = null
    var runtimeIdentityActive: BooleanFilter? = null
    var runtimeCapabilitySatisfied: BooleanFilter? = null
    var runtimeConnectionEstablished: BooleanFilter? = null
    var runtimeHealthy: BooleanFilter? = null
    var datasetId: StringFilter? = null
    var datasetName: StringFilter? = null
    var datasetReady: BooleanFilter? = null
    var datasetReadinessStatus: StringFilter? = null
    var matchedDatasetMetadataReady: BooleanFilter? = null
    var datasetAccessValidated: BooleanFilter? = null
    var datasetApprovedForTraining: BooleanFilter? = null
    var schemaCompatible: BooleanFilter? = null
    var labelCompatible: BooleanFilter? = null
    var qualityScore: BigDecimalFilter? = null
    var securityReady: BooleanFilter? = null
    var eligible: BooleanFilter? = null
    var eligibleRuntimeCount: IntegerFilter? = null
    var minimumNodesPerRound: IntegerFilter? = null
    var selectionReady: BooleanFilter? = null
    var eligibilityReason: StringFilter? = null
    var nextRequiredAction: StringFilter? = null
    var projectionUpdatedAt: RangeFilter<LocalDateTime>? = null
}


class TrainingParticipantEligibilityReadModelProjection : MetadataProjection {
    var eligibilityId: UUID? = null
    var trainingJobId: UUID? = null
    var federationId: UUID? = null
    var organizationId: UUID? = null
    var runtimeId: UUID? = null
    var featureSchemaId: UUID? = null
    var federationName: String? = null
    var organizationName: String? = null
    var featureDomain: String? = null
    var featureSchemaVersion: String? = null
    var participantStatus: String? = null
    var readinessStatus: String? = null
    var readinessStage: String? = null
    var eligibilityScore: Int? = null
    var runtimeIdentityActive: Boolean? = null
    var runtimeCapabilitySatisfied: Boolean? = null
    var runtimeConnectionEstablished: Boolean? = null
    var runtimeHealthy: Boolean? = null
    var datasetId: UUID? = null
    var datasetName: String? = null
    var datasetReady: Boolean? = null
    var datasetReadinessStatus: String? = null
    var matchedDatasetMetadataReady: Boolean? = null
    var datasetAccessValidated: Boolean? = null
    var datasetApprovedForTraining: Boolean? = null
    var schemaCompatible: Boolean? = null
    var labelCompatible: Boolean? = null
    var qualityScore: BigDecimal? = null
    var securityReady: Boolean? = null
    var eligible: Boolean? = null
    var eligibleRuntimeCount: Int? = null
    var minimumNodesPerRound: Int? = null
    var selectionReady: Boolean? = null
    var eligibilityReason: String? = null
    var ineligibleReasons: List<String> = emptyList()
    var warningReasons: List<String> = emptyList()
    var nextRequiredAction: String? = null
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

fun TrainingParticipantEligibilityReadModelProjection.toReadModel(): TrainingParticipantEligibilityReadModel =
    TrainingParticipantEligibilityReadModel(
    eligibilityId = eligibilityId,
    trainingJobId = trainingJobId,
    federationId = federationId,
    organizationId = organizationId,
    runtimeId = runtimeId,
    featureSchemaId = featureSchemaId,
    federationName = federationName,
    organizationName = organizationName,
    featureDomain = featureDomain,
    featureSchemaVersion = featureSchemaVersion,
    participantStatus = participantStatus,
    readinessStatus = readinessStatus,
    readinessStage = readinessStage,
    eligibilityScore = eligibilityScore,
    runtimeIdentityActive = runtimeIdentityActive,
    runtimeCapabilitySatisfied = runtimeCapabilitySatisfied,
    runtimeConnectionEstablished = runtimeConnectionEstablished,
    runtimeHealthy = runtimeHealthy,
    datasetId = datasetId,
    datasetName = datasetName,
    datasetReady = datasetReady,
    datasetReadinessStatus = datasetReadinessStatus,
    matchedDatasetMetadataReady = matchedDatasetMetadataReady,
    datasetAccessValidated = datasetAccessValidated,
    datasetApprovedForTraining = datasetApprovedForTraining,
    schemaCompatible = schemaCompatible,
    labelCompatible = labelCompatible,
    qualityScore = qualityScore,
    securityReady = securityReady,
    eligible = eligible,
    eligibleRuntimeCount = eligibleRuntimeCount,
    minimumNodesPerRound = minimumNodesPerRound,
    selectionReady = selectionReady,
    eligibilityReason = eligibilityReason,
    ineligibleReasons = ineligibleReasons,
    warningReasons = warningReasons,
    nextRequiredAction = nextRequiredAction,
    projectionUpdatedAt = projectionUpdatedAt,
    userId = userId,
    sessionId = sessionId,
    correlationId = correlationId,
    causationId = causationId,
    traceId = traceId,
    tenantId = tenantId
    )

interface TrainingParticipantEligibilityReadModelRepository {
    fun findAll(pageable: Pageable): Page<TrainingParticipantEligibilityReadModel>
    fun findAllByCriteria(criteria: TrainingParticipantEligibilityReadModelCriteria?, pageable: Pageable): Page<TrainingParticipantEligibilityReadModel>
    fun findById(id: UUID): TrainingParticipantEligibilityReadModel?
    fun findByIdWithAccessPolicy(id: UUID): TrainingParticipantEligibilityReadModel?
    fun findProjectionById(id: UUID): TrainingParticipantEligibilityReadModelProjection?
    fun save(projection: TrainingParticipantEligibilityReadModelProjection)
}

data class TrainingParticipantEligibilityReadModel(
    val eligibilityId: UUID?,
    val trainingJobId: UUID?,
    val federationId: UUID?,
    val organizationId: UUID?,
    val runtimeId: UUID?,
    val featureSchemaId: UUID?,
    val federationName: String?,
    val organizationName: String?,
    val featureDomain: String?,
    val featureSchemaVersion: String?,
    val participantStatus: String?,
    val readinessStatus: String?,
    val readinessStage: String?,
    val eligibilityScore: Int?,
    val runtimeIdentityActive: Boolean?,
    val runtimeCapabilitySatisfied: Boolean?,
    val runtimeConnectionEstablished: Boolean?,
    val runtimeHealthy: Boolean?,
    val datasetId: UUID?,
    val datasetName: String?,
    val datasetReady: Boolean?,
    val datasetReadinessStatus: String?,
    val matchedDatasetMetadataReady: Boolean?,
    val datasetAccessValidated: Boolean?,
    val datasetApprovedForTraining: Boolean?,
    val schemaCompatible: Boolean?,
    val labelCompatible: Boolean?,
    val qualityScore: BigDecimal?,
    val securityReady: Boolean?,
    val eligible: Boolean?,
    val eligibleRuntimeCount: Int?,
    val minimumNodesPerRound: Int?,
    val selectionReady: Boolean?,
    val eligibilityReason: String?,
    val ineligibleReasons: List<String>,
    val warningReasons: List<String>,
    val nextRequiredAction: String?,
    val projectionUpdatedAt: LocalDateTime? = null,
    val userId: String? = null,
    val sessionId: String? = null,
    val correlationId: String? = null,
    val causationId: String? = null,
    val traceId: String? = null,
    val tenantId: String? = null
)
