package tech.medo.runtimeagentoperations.infrastructure.secondary.persistence.agentruntimetelemetrylatestreadmodel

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
import tech.medo.runtimeagentoperations.agentruntimetelemetrylatest.AgentRuntimeTelemetryLatestReadModel
import tech.medo.runtimeagentoperations.agentruntimetelemetrylatest.AgentRuntimeTelemetryLatestReadModelCriteria
import tech.medo.runtimeagentoperations.agentruntimetelemetrylatest.AgentRuntimeTelemetryLatestReadModelProjection
import tech.medo.runtimeagentoperations.agentruntimetelemetrylatest.AgentRuntimeTelemetryLatestReadModelRepository
import tech.medo.runtimeagentoperations.agentruntimetelemetrylatest.toReadModel

@Repository
class JpaAgentRuntimeTelemetryLatestReadModelRepository(
    private val jpaRepository: SpringDataAgentRuntimeTelemetryLatestReadModelRepository,
    private val accessPolicyFilter: ReadModelAccessPolicyFilter,
    private val queryService: AgentRuntimeTelemetryLatestReadModelQueryService
) : AgentRuntimeTelemetryLatestReadModelRepository {
    override fun findAll(pageable: Pageable): Page<AgentRuntimeTelemetryLatestReadModel> =
        findAllByCriteria(null, pageable)

    override fun findAllByCriteria(criteria: AgentRuntimeTelemetryLatestReadModelCriteria?, pageable: Pageable): Page<AgentRuntimeTelemetryLatestReadModel> =
        jpaRepository.findAll(queryService.createSpecification(criteria).and(accessSpecification()), pageable).map { it.toProjection().toReadModel() }

    override fun findById(id: UUID): AgentRuntimeTelemetryLatestReadModel? =
        jpaRepository.findById(id).map { it.toProjection().toReadModel() }.orElse(null)

    override fun findByIdWithAccessPolicy(id: UUID): AgentRuntimeTelemetryLatestReadModel? =
        jpaRepository.findOne(idSpecification(id).and(accessSpecification())).map { it.toProjection().toReadModel() }.orElse(null)

    override fun findProjectionById(id: UUID): AgentRuntimeTelemetryLatestReadModelProjection? =
        jpaRepository.findById(id).map { it.toProjection() }.orElse(null)

    override fun save(projection: AgentRuntimeTelemetryLatestReadModelProjection) {
        jpaRepository.save(projection.toEntity())
    }

    private fun idSpecification(id: UUID): Specification<AgentRuntimeTelemetryLatestReadModelEntity> =
        Specification { root, _, criteriaBuilder ->
            criteriaBuilder.equal(root.get<UUID>("nodeId"), id)
        }

    private fun accessSpecification(): Specification<AgentRuntimeTelemetryLatestReadModelEntity> =
        accessPolicyFilter.specification(
            contextName = "RuntimeAgentOperations",
            readModelName = "AgentRuntimeTelemetryLatest",
            policy = ReadModelAccessPolicy(name = null, fields = emptyList(), rules = listOf())
        )

    private fun AgentRuntimeTelemetryLatestReadModelEntity.toProjection(): AgentRuntimeTelemetryLatestReadModelProjection =
        AgentRuntimeTelemetryLatestReadModelProjection().also {
            it.nodeId = this@toProjection.nodeId
            it.runtimeAgentId = this@toProjection.runtimeAgentId
            it.federationId = this@toProjection.federationId
            it.trainingJobId = this@toProjection.trainingJobId
            it.roundExecutionId = this@toProjection.roundExecutionId
            it.cpuLoad = this@toProjection.cpuLoad
            it.gpuLoad = this@toProjection.gpuLoad
            it.memoryLoad = this@toProjection.memoryLoad
            it.lastHeartbeatAt = this@toProjection.lastHeartbeatAt
            it.telemetryRetentionPolicy = this@toProjection.telemetryRetentionPolicy
            it.projectionUpdatedAt = this@toProjection.projectionUpdatedAt
            it.userId = this@toProjection.userId
            it.sessionId = this@toProjection.sessionId
            it.correlationId = this@toProjection.correlationId
            it.causationId = this@toProjection.causationId
            it.traceId = this@toProjection.traceId
            it.tenantId = this@toProjection.tenantId
        }

    private fun AgentRuntimeTelemetryLatestReadModelProjection.toEntity(): AgentRuntimeTelemetryLatestReadModelEntity =
        AgentRuntimeTelemetryLatestReadModelEntity().also {
            it.nodeId = this@toEntity.nodeId
            it.runtimeAgentId = this@toEntity.runtimeAgentId
            it.federationId = this@toEntity.federationId
            it.trainingJobId = this@toEntity.trainingJobId
            it.roundExecutionId = this@toEntity.roundExecutionId
            it.cpuLoad = this@toEntity.cpuLoad
            it.gpuLoad = this@toEntity.gpuLoad
            it.memoryLoad = this@toEntity.memoryLoad
            it.lastHeartbeatAt = this@toEntity.lastHeartbeatAt
            it.telemetryRetentionPolicy = this@toEntity.telemetryRetentionPolicy
            it.projectionUpdatedAt = this@toEntity.projectionUpdatedAt
            it.userId = this@toEntity.userId
            it.sessionId = this@toEntity.sessionId
            it.correlationId = this@toEntity.correlationId
            it.causationId = this@toEntity.causationId
            it.traceId = this@toEntity.traceId
            it.tenantId = this@toEntity.tenantId
        }
        }
