package tech.medo.runtimeagentoperations.infrastructure.secondary.persistence.agentruntimenodeinventorycatalogreadmodel

import org.springframework.data.jpa.domain.Specification
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Repository

import java.util.UUID;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import com.fasterxml.jackson.annotation.JsonFormat;

import tech.medo.shared.application.access.ReadModelAccessPolicy
import tech.medo.shared.application.access.ReadModelAccessRule
import tech.medo.shared.application.access.ReadModelAccessPolicyFilter
import tech.medo.runtimeagentoperations.agentruntimenodeinventorycatalog.AgentRuntimeNodeInventoryCatalogReadModel
import tech.medo.runtimeagentoperations.agentruntimenodeinventorycatalog.AgentRuntimeNodeInventoryCatalogReadModelCriteria
import tech.medo.runtimeagentoperations.agentruntimenodeinventorycatalog.AgentRuntimeNodeInventoryCatalogReadModelProjection
import tech.medo.runtimeagentoperations.agentruntimenodeinventorycatalog.AgentRuntimeNodeInventoryCatalogReadModelRepository
import tech.medo.runtimeagentoperations.agentruntimenodeinventorycatalog.toReadModel

@Repository
class JpaAgentRuntimeNodeInventoryCatalogReadModelRepository(
    private val jpaRepository: SpringDataAgentRuntimeNodeInventoryCatalogReadModelRepository,
    private val accessPolicyFilter: ReadModelAccessPolicyFilter,
    private val queryService: AgentRuntimeNodeInventoryCatalogReadModelQueryService
) : AgentRuntimeNodeInventoryCatalogReadModelRepository {
    override fun findAll(pageable: Pageable): Page<AgentRuntimeNodeInventoryCatalogReadModel> =
        findAllByCriteria(null, pageable)

    override fun findAllByCriteria(criteria: AgentRuntimeNodeInventoryCatalogReadModelCriteria?, pageable: Pageable): Page<AgentRuntimeNodeInventoryCatalogReadModel> =
        jpaRepository.findAll(queryService.createSpecification(criteria).and(accessSpecification()), pageable).map { it.toProjection().toReadModel() }

    override fun findById(id: UUID): AgentRuntimeNodeInventoryCatalogReadModel? =
        jpaRepository.findById(id).map { it.toProjection().toReadModel() }.orElse(null)

    override fun findByIdWithAccessPolicy(id: UUID): AgentRuntimeNodeInventoryCatalogReadModel? =
        jpaRepository.findOne(idSpecification(id).and(accessSpecification())).map { it.toProjection().toReadModel() }.orElse(null)

    override fun findProjectionById(id: UUID): AgentRuntimeNodeInventoryCatalogReadModelProjection? =
        jpaRepository.findById(id).map { it.toProjection() }.orElse(null)

    override fun save(projection: AgentRuntimeNodeInventoryCatalogReadModelProjection) {
        jpaRepository.save(projection.toEntity())
    }

    private fun idSpecification(id: UUID): Specification<AgentRuntimeNodeInventoryCatalogReadModelEntity> =
        Specification { root, _, criteriaBuilder ->
            criteriaBuilder.equal(root.get<UUID>("runtimeNodeInventoryReportId"), id)
        }

    private fun accessSpecification(): Specification<AgentRuntimeNodeInventoryCatalogReadModelEntity> =
        accessPolicyFilter.specification(
            contextName = "RuntimeAgentOperations",
            readModelName = "AgentRuntimeNodeInventoryCatalog",
            policy = ReadModelAccessPolicy(name = null, fields = emptyList(), rules = listOf())
        )

    private fun AgentRuntimeNodeInventoryCatalogReadModelEntity.toProjection(): AgentRuntimeNodeInventoryCatalogReadModelProjection =
        AgentRuntimeNodeInventoryCatalogReadModelProjection().also {
            it.nodeId = this@toProjection.nodeId
            it.runtimeNodeInventoryReportId = this@toProjection.runtimeNodeInventoryReportId
            it.organizationId = this@toProjection.organizationId
            it.runtimeInfrastructureId = this@toProjection.runtimeInfrastructureId
            it.runtimeAgentId = this@toProjection.runtimeAgentId
            it.organizationName = this@toProjection.organizationName
            it.runtimeNodeName = this@toProjection.runtimeNodeName
            it.infrastructureNodeId = this@toProjection.infrastructureNodeId
            it.runtimeNodeRole = this@toProjection.runtimeNodeRole
            it.nodeReady = this@toProjection.nodeReady
            it.runtimeEngineVersion = this@toProjection.runtimeEngineVersion
            it.containerEngineVersion = this@toProjection.containerEngineVersion
            it.operatingSystem = this@toProjection.operatingSystem
            it.architecture = this@toProjection.architecture
            it.inventoryHash = this@toProjection.inventoryHash
            it.discoveredAt = this@toProjection.discoveredAt
            it.projectionUpdatedAt = this@toProjection.projectionUpdatedAt
            it.userId = this@toProjection.userId
            it.sessionId = this@toProjection.sessionId
            it.correlationId = this@toProjection.correlationId
            it.causationId = this@toProjection.causationId
            it.traceId = this@toProjection.traceId
            it.tenantId = this@toProjection.tenantId
        }

    private fun AgentRuntimeNodeInventoryCatalogReadModelProjection.toEntity(): AgentRuntimeNodeInventoryCatalogReadModelEntity =
        AgentRuntimeNodeInventoryCatalogReadModelEntity().also {
            it.nodeId = this@toEntity.nodeId
            it.runtimeNodeInventoryReportId = this@toEntity.runtimeNodeInventoryReportId
            it.organizationId = this@toEntity.organizationId
            it.runtimeInfrastructureId = this@toEntity.runtimeInfrastructureId
            it.runtimeAgentId = this@toEntity.runtimeAgentId
            it.organizationName = this@toEntity.organizationName
            it.runtimeNodeName = this@toEntity.runtimeNodeName
            it.infrastructureNodeId = this@toEntity.infrastructureNodeId
            it.runtimeNodeRole = this@toEntity.runtimeNodeRole
            it.nodeReady = this@toEntity.nodeReady
            it.runtimeEngineVersion = this@toEntity.runtimeEngineVersion
            it.containerEngineVersion = this@toEntity.containerEngineVersion
            it.operatingSystem = this@toEntity.operatingSystem
            it.architecture = this@toEntity.architecture
            it.inventoryHash = this@toEntity.inventoryHash
            it.discoveredAt = this@toEntity.discoveredAt
            it.projectionUpdatedAt = this@toEntity.projectionUpdatedAt
            it.userId = this@toEntity.userId
            it.sessionId = this@toEntity.sessionId
            it.correlationId = this@toEntity.correlationId
            it.causationId = this@toEntity.causationId
            it.traceId = this@toEntity.traceId
            it.tenantId = this@toEntity.tenantId
        }
        }
