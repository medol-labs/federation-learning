package tech.medo.datasetgovernance.infrastructure.secondary.persistence.runtimedatasetmetadatacatalogreadmodel

import org.springframework.data.jpa.domain.Specification
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Repository

import java.util.UUID;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import com.fasterxml.jackson.annotation.JsonFormat;

import tech.medo.shared.application.access.ReadModelAccessPolicy
import tech.medo.shared.application.access.ReadModelAccessRule
import tech.medo.shared.application.access.ReadModelAccessPolicyFilter
import tech.medo.datasetgovernance.runtimedatasetmetadatacatalog.RuntimeDatasetMetadataCatalogReadModel
import tech.medo.datasetgovernance.runtimedatasetmetadatacatalog.RuntimeDatasetMetadataCatalogReadModelCriteria
import tech.medo.datasetgovernance.runtimedatasetmetadatacatalog.RuntimeDatasetMetadataCatalogReadModelProjection
import tech.medo.datasetgovernance.runtimedatasetmetadatacatalog.RuntimeDatasetMetadataCatalogReadModelRepository
import tech.medo.datasetgovernance.runtimedatasetmetadatacatalog.toReadModel

@Repository
class JpaRuntimeDatasetMetadataCatalogReadModelRepository(
    private val jpaRepository: SpringDataRuntimeDatasetMetadataCatalogReadModelRepository,
    private val accessPolicyFilter: ReadModelAccessPolicyFilter,
    private val queryService: RuntimeDatasetMetadataCatalogReadModelQueryService
) : RuntimeDatasetMetadataCatalogReadModelRepository {
    override fun findAll(pageable: Pageable): Page<RuntimeDatasetMetadataCatalogReadModel> =
        findAllByCriteria(null, pageable)

    override fun findAllByCriteria(criteria: RuntimeDatasetMetadataCatalogReadModelCriteria?, pageable: Pageable): Page<RuntimeDatasetMetadataCatalogReadModel> =
        jpaRepository.findAll(queryService.createSpecification(criteria).and(accessSpecification()), pageable).map { it.toProjection().toReadModel() }

    override fun findById(id: UUID): RuntimeDatasetMetadataCatalogReadModel? =
        jpaRepository.findById(id).map { it.toProjection().toReadModel() }.orElse(null)

    override fun findByIdWithAccessPolicy(id: UUID): RuntimeDatasetMetadataCatalogReadModel? =
        jpaRepository.findOne(idSpecification(id).and(accessSpecification())).map { it.toProjection().toReadModel() }.orElse(null)

    override fun findProjectionById(id: UUID): RuntimeDatasetMetadataCatalogReadModelProjection? =
        jpaRepository.findById(id).map { it.toProjection() }.orElse(null)

    override fun save(projection: RuntimeDatasetMetadataCatalogReadModelProjection) {
        jpaRepository.save(projection.toEntity())
    }

    private fun idSpecification(id: UUID): Specification<RuntimeDatasetMetadataCatalogReadModelEntity> =
        Specification { root, _, criteriaBuilder ->
            criteriaBuilder.equal(root.get<UUID>("runtimeDatasetBindingId"), id)
        }

    private fun accessSpecification(): Specification<RuntimeDatasetMetadataCatalogReadModelEntity> =
        accessPolicyFilter.specification(
            contextName = "DatasetGovernance",
            readModelName = "RuntimeDatasetMetadataCatalog",
            policy = ReadModelAccessPolicy(name = null, fields = emptyList(), rules = listOf())
        )

    private fun RuntimeDatasetMetadataCatalogReadModelEntity.toProjection(): RuntimeDatasetMetadataCatalogReadModelProjection =
        RuntimeDatasetMetadataCatalogReadModelProjection().also {
            it.runtimeDatasetBindingId = this@toProjection.runtimeDatasetBindingId
            it.metadataReportId = this@toProjection.metadataReportId
            it.datasetId = this@toProjection.datasetId
            it.organizationId = this@toProjection.organizationId
            it.organizationName = this@toProjection.organizationName
            it.runtimeId = this@toProjection.runtimeId
            it.runtimeName = this@toProjection.runtimeName
            it.featureSchemaId = this@toProjection.featureSchemaId
            it.featureDomain = this@toProjection.featureDomain
            it.featureSchemaVersion = this@toProjection.featureSchemaVersion
            it.datasetName = this@toProjection.datasetName
            it.sampleCount = this@toProjection.sampleCount
            it.featureCount = this@toProjection.featureCount
            it.schemaCompatible = this@toProjection.schemaCompatible
            it.labelCompatible = this@toProjection.labelCompatible
            it.missingValueRate = this@toProjection.missingValueRate
            it.duplicateRate = this@toProjection.duplicateRate
            it.qualityScore = this@toProjection.qualityScore
            it.nonIidScore = this@toProjection.nonIidScore
            it.classBalanceScore = this@toProjection.classBalanceScore
            it.profilingStatus = this@toProjection.profilingStatus
            it.failureReason = this@toProjection.failureReason
            it.profiledAt = this@toProjection.profiledAt
            it.projectionUpdatedAt = this@toProjection.projectionUpdatedAt
            it.userId = this@toProjection.userId
            it.sessionId = this@toProjection.sessionId
            it.correlationId = this@toProjection.correlationId
            it.causationId = this@toProjection.causationId
            it.traceId = this@toProjection.traceId
            it.tenantId = this@toProjection.tenantId
        }

    private fun RuntimeDatasetMetadataCatalogReadModelProjection.toEntity(): RuntimeDatasetMetadataCatalogReadModelEntity =
        RuntimeDatasetMetadataCatalogReadModelEntity().also {
            it.runtimeDatasetBindingId = this@toEntity.runtimeDatasetBindingId
            it.metadataReportId = this@toEntity.metadataReportId
            it.datasetId = this@toEntity.datasetId
            it.organizationId = this@toEntity.organizationId
            it.organizationName = this@toEntity.organizationName
            it.runtimeId = this@toEntity.runtimeId
            it.runtimeName = this@toEntity.runtimeName
            it.featureSchemaId = this@toEntity.featureSchemaId
            it.featureDomain = this@toEntity.featureDomain
            it.featureSchemaVersion = this@toEntity.featureSchemaVersion
            it.datasetName = this@toEntity.datasetName
            it.sampleCount = this@toEntity.sampleCount
            it.featureCount = this@toEntity.featureCount
            it.schemaCompatible = this@toEntity.schemaCompatible
            it.labelCompatible = this@toEntity.labelCompatible
            it.missingValueRate = this@toEntity.missingValueRate
            it.duplicateRate = this@toEntity.duplicateRate
            it.qualityScore = this@toEntity.qualityScore
            it.nonIidScore = this@toEntity.nonIidScore
            it.classBalanceScore = this@toEntity.classBalanceScore
            it.profilingStatus = this@toEntity.profilingStatus
            it.failureReason = this@toEntity.failureReason
            it.profiledAt = this@toEntity.profiledAt
            it.projectionUpdatedAt = this@toEntity.projectionUpdatedAt
            it.userId = this@toEntity.userId
            it.sessionId = this@toEntity.sessionId
            it.correlationId = this@toEntity.correlationId
            it.causationId = this@toEntity.causationId
            it.traceId = this@toEntity.traceId
            it.tenantId = this@toEntity.tenantId
        }
        }
