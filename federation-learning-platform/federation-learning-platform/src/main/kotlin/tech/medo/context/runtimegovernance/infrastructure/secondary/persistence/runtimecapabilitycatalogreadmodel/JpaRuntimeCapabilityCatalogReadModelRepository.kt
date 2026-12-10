package tech.medo.runtimegovernance.infrastructure.secondary.persistence.runtimecapabilitycatalogreadmodel

import org.springframework.data.jpa.domain.Specification
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Repository
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue

import java.util.UUID;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import com.fasterxml.jackson.annotation.JsonFormat;

import tech.medo.shared.application.access.ReadModelAccessPolicy
import tech.medo.shared.application.access.ReadModelAccessRule
import tech.medo.shared.application.access.ReadModelAccessPolicyFilter
import tech.medo.runtimegovernance.runtimecapabilitycatalog.RuntimeCapabilityCatalogReadModel
import tech.medo.runtimegovernance.runtimecapabilitycatalog.RuntimeCapabilityCatalogReadModelCriteria
import tech.medo.runtimegovernance.runtimecapabilitycatalog.RuntimeCapabilityCatalogReadModelProjection
import tech.medo.runtimegovernance.runtimecapabilitycatalog.RuntimeCapabilityCatalogReadModelRepository
import tech.medo.runtimegovernance.runtimecapabilitycatalog.toReadModel

@Repository
class JpaRuntimeCapabilityCatalogReadModelRepository(
    private val jpaRepository: SpringDataRuntimeCapabilityCatalogReadModelRepository,
    private val accessPolicyFilter: ReadModelAccessPolicyFilter,
    private val queryService: RuntimeCapabilityCatalogReadModelQueryService,
    private val objectMapper: ObjectMapper
) : RuntimeCapabilityCatalogReadModelRepository {
    override fun findAll(pageable: Pageable): Page<RuntimeCapabilityCatalogReadModel> =
        findAllByCriteria(null, pageable)

    override fun findAllByCriteria(criteria: RuntimeCapabilityCatalogReadModelCriteria?, pageable: Pageable): Page<RuntimeCapabilityCatalogReadModel> =
        jpaRepository.findAll(queryService.createSpecification(criteria).and(accessSpecification()), pageable).map { it.toProjection().toReadModel() }

    override fun findById(id: UUID): RuntimeCapabilityCatalogReadModel? =
        jpaRepository.findById(id).map { it.toProjection().toReadModel() }.orElse(null)

    override fun findByIdWithAccessPolicy(id: UUID): RuntimeCapabilityCatalogReadModel? =
        jpaRepository.findOne(idSpecification(id).and(accessSpecification())).map { it.toProjection().toReadModel() }.orElse(null)

    override fun findProjectionById(id: UUID): RuntimeCapabilityCatalogReadModelProjection? =
        jpaRepository.findById(id).map { it.toProjection() }.orElse(null)

    override fun save(projection: RuntimeCapabilityCatalogReadModelProjection) {
        jpaRepository.save(projection.toEntity())
    }

    private fun idSpecification(id: UUID): Specification<RuntimeCapabilityCatalogReadModelEntity> =
        Specification { root, _, criteriaBuilder ->
            criteriaBuilder.equal(root.get<UUID>("runtimeId"), id)
        }

    private fun accessSpecification(): Specification<RuntimeCapabilityCatalogReadModelEntity> =
        accessPolicyFilter.specification(
            contextName = "RuntimeGovernance",
            readModelName = "RuntimeCapabilityCatalog",
            policy = ReadModelAccessPolicy(name = null, fields = emptyList(), rules = listOf())
        )

    private fun RuntimeCapabilityCatalogReadModelEntity.toProjection(): RuntimeCapabilityCatalogReadModelProjection =
        RuntimeCapabilityCatalogReadModelProjection().also {
            it.runtimeId = this@toProjection.runtimeId
            it.capabilityTypes = this@toProjection.capabilityTypes?.let { json -> objectMapper.readValue(json, object : com.fasterxml.jackson.core.type.TypeReference<List<String>>() {}) } ?: emptyList()
            it.capabilityStatus = this@toProjection.capabilityStatus
            it.detectedAt = this@toProjection.detectedAt
            it.projectionUpdatedAt = this@toProjection.projectionUpdatedAt
            it.userId = this@toProjection.userId
            it.sessionId = this@toProjection.sessionId
            it.correlationId = this@toProjection.correlationId
            it.causationId = this@toProjection.causationId
            it.traceId = this@toProjection.traceId
            it.tenantId = this@toProjection.tenantId
        }

    private fun RuntimeCapabilityCatalogReadModelProjection.toEntity(): RuntimeCapabilityCatalogReadModelEntity =
        RuntimeCapabilityCatalogReadModelEntity().also {
            it.runtimeId = this@toEntity.runtimeId
            it.capabilityTypes = objectMapper.writeValueAsString(this@toEntity.capabilityTypes)
            it.capabilityStatus = this@toEntity.capabilityStatus
            it.detectedAt = this@toEntity.detectedAt
            it.projectionUpdatedAt = this@toEntity.projectionUpdatedAt
            it.userId = this@toEntity.userId
            it.sessionId = this@toEntity.sessionId
            it.correlationId = this@toEntity.correlationId
            it.causationId = this@toEntity.causationId
            it.traceId = this@toEntity.traceId
            it.tenantId = this@toEntity.tenantId
        }
        }
