package tech.medo.modelrepository.modelartifactcatalog

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import tech.medo.shared.application.metadata.MetadataProjection
import java.util.UUID
import java.math.BigDecimal
import tech.medo.modelrepository.domain.states.ModelArtifactStateEnum
import java.time.LocalDateTime
import org.springframework.format.annotation.DateTimeFormat
import com.fasterxml.jackson.annotation.JsonFormat
import tech.jhipster.service.filter.BigDecimalFilter
import tech.jhipster.service.filter.BooleanFilter
import tech.jhipster.service.filter.Filter
import tech.jhipster.service.filter.IntegerFilter
import tech.jhipster.service.filter.RangeFilter
import tech.jhipster.service.filter.StringFilter


class ModelArtifactCatalogReadModelQuery

class ModelArtifactCatalogReadModelCriteria {
    var modelId: StringFilter? = null
    var modelName: StringFilter? = null
    var modelPlugin: StringFilter? = null
    var modelVersion: StringFilter? = null
    var modelDescription: StringFilter? = null
    var sourceType: StringFilter? = null
    var modelScope: StringFilter? = null
    var modelArtifactUri: StringFilter? = null
    var modelRegistryRef: StringFilter? = null
    var modelFormat: StringFilter? = null
    var modelArtifactDigest: StringFilter? = null
    var modelSignatureUri: StringFilter? = null
    var modelSizeBytes: IntegerFilter? = null
    var personalizedModelStorageLocation: StringFilter? = null
    var platformManagedArtifactRef: StringFilter? = null
    var trainingJobId: StringFilter? = null
    var roundId: StringFilter? = null
    var trainingJobObjective: StringFilter? = null
    var personalizationMode: StringFilter? = null
    var personalizationTargetType: StringFilter? = null
    var personalizationTargetId: StringFilter? = null
    var personalizationCohortId: StringFilter? = null
    var baseGlobalModelId: StringFilter? = null
    var trainingRunConfigurationId: StringFilter? = null
    var featureSchemaId: StringFilter? = null
    var featureSchemaVersion: StringFilter? = null
    var roundNumber: IntegerFilter? = null
    var modelInputConfig: StringFilter? = null
    var trainingSnapshot: StringFilter? = null
    var evaluationTaskType: StringFilter? = null
    var evaluationSummary: StringFilter? = null
    var validationDatasetVersion: StringFilter? = null
    var validationDatasetDigest: StringFilter? = null
    var evaluatedSampleCount: IntegerFilter? = null
    var globalAccuracy: BigDecimalFilter? = null
    var selectedForJob: BooleanFilter? = null
    var state: Filter<ModelArtifactStateEnum>? = null
    var registeredAt: RangeFilter<LocalDateTime>? = null
    var projectionUpdatedAt: RangeFilter<LocalDateTime>? = null
}


class ModelArtifactCatalogReadModelProjection : MetadataProjection {
    var modelId: UUID? = null
    var modelName: String? = null
    var modelPlugin: String? = null
    var modelVersion: String? = null
    var modelDescription: String? = null
    var sourceType: String? = null
    var modelScope: String? = null
    var modelArtifactUri: String? = null
    var modelRegistryRef: String? = null
    var modelFormat: String? = null
    var modelArtifactDigest: String? = null
    var modelSignatureUri: String? = null
    var modelSizeBytes: Int? = null
    var personalizedModelStorageLocation: String? = null
    var platformManagedArtifactRef: String? = null
    var trainingJobId: UUID? = null
    var roundId: UUID? = null
    var trainingJobObjective: String? = null
    var personalizationMode: String? = null
    var personalizationTargetType: String? = null
    var personalizationTargetId: UUID? = null
    var personalizationCohortId: UUID? = null
    var baseGlobalModelId: UUID? = null
    var trainingRunConfigurationId: UUID? = null
    var featureSchemaId: UUID? = null
    var featureSchemaVersion: String? = null
    var roundNumber: Int? = null
    var modelInputConfig: String? = null
    var trainingSnapshot: String? = null
    var evaluationTaskType: String? = null
    var evaluationSummary: String? = null
    var validationDatasetVersion: String? = null
    var validationDatasetDigest: String? = null
    var evaluatedSampleCount: Int? = null
    var globalAccuracy: BigDecimal? = null
    var selectedForJob: Boolean? = null
    var state: ModelArtifactStateEnum? = null
    var registeredAt: LocalDateTime? = null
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

fun ModelArtifactCatalogReadModelProjection.toReadModel(): ModelArtifactCatalogReadModel =
    ModelArtifactCatalogReadModel(
    modelId = modelId,
    modelName = modelName,
    modelPlugin = modelPlugin,
    modelVersion = modelVersion,
    modelDescription = modelDescription,
    sourceType = sourceType,
    modelScope = modelScope,
    modelArtifactUri = modelArtifactUri,
    modelRegistryRef = modelRegistryRef,
    modelFormat = modelFormat,
    modelArtifactDigest = modelArtifactDigest,
    modelSignatureUri = modelSignatureUri,
    modelSizeBytes = modelSizeBytes,
    personalizedModelStorageLocation = personalizedModelStorageLocation,
    platformManagedArtifactRef = platformManagedArtifactRef,
    trainingJobId = trainingJobId,
    roundId = roundId,
    trainingJobObjective = trainingJobObjective,
    personalizationMode = personalizationMode,
    personalizationTargetType = personalizationTargetType,
    personalizationTargetId = personalizationTargetId,
    personalizationCohortId = personalizationCohortId,
    baseGlobalModelId = baseGlobalModelId,
    trainingRunConfigurationId = trainingRunConfigurationId,
    featureSchemaId = featureSchemaId,
    featureSchemaVersion = featureSchemaVersion,
    roundNumber = roundNumber,
    modelInputConfig = modelInputConfig,
    trainingSnapshot = trainingSnapshot,
    evaluationTaskType = evaluationTaskType,
    evaluationSummary = evaluationSummary,
    validationDatasetVersion = validationDatasetVersion,
    validationDatasetDigest = validationDatasetDigest,
    evaluatedSampleCount = evaluatedSampleCount,
    globalAccuracy = globalAccuracy,
    selectedForJob = selectedForJob,
    state = state,
    registeredAt = registeredAt,
    projectionUpdatedAt = projectionUpdatedAt,
    userId = userId,
    sessionId = sessionId,
    correlationId = correlationId,
    causationId = causationId,
    traceId = traceId,
    tenantId = tenantId
    )

interface ModelArtifactCatalogReadModelRepository {
    fun findAll(pageable: Pageable): Page<ModelArtifactCatalogReadModel>
    fun findAllByCriteria(criteria: ModelArtifactCatalogReadModelCriteria?, pageable: Pageable): Page<ModelArtifactCatalogReadModel>
    fun findById(id: UUID): ModelArtifactCatalogReadModel?
    fun findByIdWithAccessPolicy(id: UUID): ModelArtifactCatalogReadModel?
    fun findProjectionById(id: UUID): ModelArtifactCatalogReadModelProjection?
    fun save(projection: ModelArtifactCatalogReadModelProjection)
}

data class ModelArtifactCatalogReadModel(
    val modelId: UUID?,
    val modelName: String?,
    val modelPlugin: String?,
    val modelVersion: String?,
    val modelDescription: String?,
    val sourceType: String?,
    val modelScope: String?,
    val modelArtifactUri: String?,
    val modelRegistryRef: String?,
    val modelFormat: String?,
    val modelArtifactDigest: String?,
    val modelSignatureUri: String?,
    val modelSizeBytes: Int?,
    val personalizedModelStorageLocation: String?,
    val platformManagedArtifactRef: String?,
    val trainingJobId: UUID?,
    val roundId: UUID?,
    val trainingJobObjective: String?,
    val personalizationMode: String?,
    val personalizationTargetType: String?,
    val personalizationTargetId: UUID?,
    val personalizationCohortId: UUID?,
    val baseGlobalModelId: UUID?,
    val trainingRunConfigurationId: UUID?,
    val featureSchemaId: UUID?,
    val featureSchemaVersion: String?,
    val roundNumber: Int?,
    val modelInputConfig: String?,
    val trainingSnapshot: String?,
    val evaluationTaskType: String?,
    val evaluationSummary: String?,
    val validationDatasetVersion: String?,
    val validationDatasetDigest: String?,
    val evaluatedSampleCount: Int?,
    val globalAccuracy: BigDecimal?,
    val selectedForJob: Boolean?,
    val state: ModelArtifactStateEnum?,
    val registeredAt: LocalDateTime?,
    val projectionUpdatedAt: LocalDateTime? = null,
    val userId: String? = null,
    val sessionId: String? = null,
    val correlationId: String? = null,
    val causationId: String? = null,
    val traceId: String? = null,
    val tenantId: String? = null
)
