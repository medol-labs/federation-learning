package tech.medo.modelrepository.infrastructure.secondary.persistence.modelartifactcatalogreadmodel

import org.springframework.data.jpa.domain.Specification
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Repository

import java.util.UUID;
import java.math.BigDecimal;
import tech.medo.modelrepository.domain.states.ModelArtifactStateEnum;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import com.fasterxml.jackson.annotation.JsonFormat;

import tech.medo.shared.application.access.ReadModelAccessPolicy
import tech.medo.shared.application.access.ReadModelAccessRule
import tech.medo.shared.application.access.ReadModelAccessPolicyFilter
import tech.medo.modelrepository.modelartifactcatalog.ModelArtifactCatalogReadModel
import tech.medo.modelrepository.modelartifactcatalog.ModelArtifactCatalogReadModelCriteria
import tech.medo.modelrepository.modelartifactcatalog.ModelArtifactCatalogReadModelProjection
import tech.medo.modelrepository.modelartifactcatalog.ModelArtifactCatalogReadModelRepository
import tech.medo.modelrepository.modelartifactcatalog.toReadModel

@Repository
class JpaModelArtifactCatalogReadModelRepository(
    private val jpaRepository: SpringDataModelArtifactCatalogReadModelRepository,
    private val accessPolicyFilter: ReadModelAccessPolicyFilter,
    private val queryService: ModelArtifactCatalogReadModelQueryService
) : ModelArtifactCatalogReadModelRepository {
    override fun findAll(pageable: Pageable): Page<ModelArtifactCatalogReadModel> =
        findAllByCriteria(null, pageable)

    override fun findAllByCriteria(criteria: ModelArtifactCatalogReadModelCriteria?, pageable: Pageable): Page<ModelArtifactCatalogReadModel> =
        jpaRepository.findAll(queryService.createSpecification(criteria).and(accessSpecification()), pageable).map { it.toProjection().toReadModel() }

    override fun findById(id: UUID): ModelArtifactCatalogReadModel? =
        jpaRepository.findById(id).map { it.toProjection().toReadModel() }.orElse(null)

    override fun findByIdWithAccessPolicy(id: UUID): ModelArtifactCatalogReadModel? =
        jpaRepository.findOne(idSpecification(id).and(accessSpecification())).map { it.toProjection().toReadModel() }.orElse(null)

    override fun findProjectionById(id: UUID): ModelArtifactCatalogReadModelProjection? =
        jpaRepository.findById(id).map { it.toProjection() }.orElse(null)

    override fun save(projection: ModelArtifactCatalogReadModelProjection) {
        jpaRepository.save(projection.toEntity())
    }

    private fun idSpecification(id: UUID): Specification<ModelArtifactCatalogReadModelEntity> =
        Specification { root, _, criteriaBuilder ->
            criteriaBuilder.equal(root.get<UUID>("modelId"), id)
        }

    private fun accessSpecification(): Specification<ModelArtifactCatalogReadModelEntity> =
        accessPolicyFilter.specification(
            contextName = "ModelRepository",
            readModelName = "ModelArtifactCatalog",
            policy = ReadModelAccessPolicy(name = null, fields = emptyList(), rules = listOf())
        )

    private fun ModelArtifactCatalogReadModelEntity.toProjection(): ModelArtifactCatalogReadModelProjection =
        ModelArtifactCatalogReadModelProjection().also {
            it.modelId = this@toProjection.modelId
            it.modelName = this@toProjection.modelName
            it.modelPlugin = this@toProjection.modelPlugin
            it.modelVersion = this@toProjection.modelVersion
            it.modelDescription = this@toProjection.modelDescription
            it.sourceType = this@toProjection.sourceType
            it.modelScope = this@toProjection.modelScope
            it.modelArtifactUri = this@toProjection.modelArtifactUri
            it.modelRegistryRef = this@toProjection.modelRegistryRef
            it.modelFormat = this@toProjection.modelFormat
            it.modelArtifactDigest = this@toProjection.modelArtifactDigest
            it.modelSignatureUri = this@toProjection.modelSignatureUri
            it.modelSizeBytes = this@toProjection.modelSizeBytes
            it.personalizedModelStorageLocation = this@toProjection.personalizedModelStorageLocation
            it.platformManagedArtifactRef = this@toProjection.platformManagedArtifactRef
            it.trainingJobId = this@toProjection.trainingJobId
            it.roundId = this@toProjection.roundId
            it.trainingJobObjective = this@toProjection.trainingJobObjective
            it.personalizationMode = this@toProjection.personalizationMode
            it.personalizationTargetType = this@toProjection.personalizationTargetType
            it.personalizationTargetId = this@toProjection.personalizationTargetId
            it.personalizationCohortId = this@toProjection.personalizationCohortId
            it.baseGlobalModelId = this@toProjection.baseGlobalModelId
            it.trainingRunConfigurationId = this@toProjection.trainingRunConfigurationId
            it.featureSchemaId = this@toProjection.featureSchemaId
            it.featureSchemaVersion = this@toProjection.featureSchemaVersion
            it.roundNumber = this@toProjection.roundNumber
            it.modelInputConfig = this@toProjection.modelInputConfig
            it.trainingSnapshot = this@toProjection.trainingSnapshot
            it.evaluationTaskType = this@toProjection.evaluationTaskType
            it.evaluationSummary = this@toProjection.evaluationSummary
            it.validationDatasetVersion = this@toProjection.validationDatasetVersion
            it.validationDatasetDigest = this@toProjection.validationDatasetDigest
            it.evaluatedSampleCount = this@toProjection.evaluatedSampleCount
            it.globalAccuracy = this@toProjection.globalAccuracy
            it.selectedForJob = this@toProjection.selectedForJob
            it.state = this@toProjection.state
            it.registeredAt = this@toProjection.registeredAt
            it.projectionUpdatedAt = this@toProjection.projectionUpdatedAt
            it.userId = this@toProjection.userId
            it.sessionId = this@toProjection.sessionId
            it.correlationId = this@toProjection.correlationId
            it.causationId = this@toProjection.causationId
            it.traceId = this@toProjection.traceId
            it.tenantId = this@toProjection.tenantId
        }

    private fun ModelArtifactCatalogReadModelProjection.toEntity(): ModelArtifactCatalogReadModelEntity =
        ModelArtifactCatalogReadModelEntity().also {
            it.modelId = this@toEntity.modelId
            it.modelName = this@toEntity.modelName
            it.modelPlugin = this@toEntity.modelPlugin
            it.modelVersion = this@toEntity.modelVersion
            it.modelDescription = this@toEntity.modelDescription
            it.sourceType = this@toEntity.sourceType
            it.modelScope = this@toEntity.modelScope
            it.modelArtifactUri = this@toEntity.modelArtifactUri
            it.modelRegistryRef = this@toEntity.modelRegistryRef
            it.modelFormat = this@toEntity.modelFormat
            it.modelArtifactDigest = this@toEntity.modelArtifactDigest
            it.modelSignatureUri = this@toEntity.modelSignatureUri
            it.modelSizeBytes = this@toEntity.modelSizeBytes
            it.personalizedModelStorageLocation = this@toEntity.personalizedModelStorageLocation
            it.platformManagedArtifactRef = this@toEntity.platformManagedArtifactRef
            it.trainingJobId = this@toEntity.trainingJobId
            it.roundId = this@toEntity.roundId
            it.trainingJobObjective = this@toEntity.trainingJobObjective
            it.personalizationMode = this@toEntity.personalizationMode
            it.personalizationTargetType = this@toEntity.personalizationTargetType
            it.personalizationTargetId = this@toEntity.personalizationTargetId
            it.personalizationCohortId = this@toEntity.personalizationCohortId
            it.baseGlobalModelId = this@toEntity.baseGlobalModelId
            it.trainingRunConfigurationId = this@toEntity.trainingRunConfigurationId
            it.featureSchemaId = this@toEntity.featureSchemaId
            it.featureSchemaVersion = this@toEntity.featureSchemaVersion
            it.roundNumber = this@toEntity.roundNumber
            it.modelInputConfig = this@toEntity.modelInputConfig
            it.trainingSnapshot = this@toEntity.trainingSnapshot
            it.evaluationTaskType = this@toEntity.evaluationTaskType
            it.evaluationSummary = this@toEntity.evaluationSummary
            it.validationDatasetVersion = this@toEntity.validationDatasetVersion
            it.validationDatasetDigest = this@toEntity.validationDatasetDigest
            it.evaluatedSampleCount = this@toEntity.evaluatedSampleCount
            it.globalAccuracy = this@toEntity.globalAccuracy
            it.selectedForJob = this@toEntity.selectedForJob
            it.state = this@toEntity.state
            it.registeredAt = this@toEntity.registeredAt
            it.projectionUpdatedAt = this@toEntity.projectionUpdatedAt
            it.userId = this@toEntity.userId
            it.sessionId = this@toEntity.sessionId
            it.correlationId = this@toEntity.correlationId
            it.causationId = this@toEntity.causationId
            it.traceId = this@toEntity.traceId
            it.tenantId = this@toEntity.tenantId
        }
        }
