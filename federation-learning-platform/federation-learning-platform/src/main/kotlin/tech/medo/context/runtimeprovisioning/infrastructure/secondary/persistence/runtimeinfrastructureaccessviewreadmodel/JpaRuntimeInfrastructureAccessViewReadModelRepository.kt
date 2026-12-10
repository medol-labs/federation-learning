package tech.medo.runtimeprovisioning.infrastructure.secondary.persistence.runtimeinfrastructureaccessviewreadmodel

import org.springframework.data.jpa.domain.Specification
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Repository

import java.util.UUID;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import com.fasterxml.jackson.annotation.JsonFormat;
import tech.medo.runtimeprovisioning.domain.states.RuntimeInfrastructureStateEnum;

import tech.medo.shared.application.access.ReadModelAccessPolicy
import tech.medo.shared.application.access.ReadModelAccessRule
import tech.medo.shared.application.access.ReadModelAccessPolicyFilter
import tech.medo.runtimeprovisioning.runtimeinfrastructureaccessview.RuntimeInfrastructureAccessViewReadModel
import tech.medo.runtimeprovisioning.runtimeinfrastructureaccessview.RuntimeInfrastructureAccessViewReadModelCriteria
import tech.medo.runtimeprovisioning.runtimeinfrastructureaccessview.RuntimeInfrastructureAccessViewReadModelProjection
import tech.medo.runtimeprovisioning.runtimeinfrastructureaccessview.RuntimeInfrastructureAccessViewReadModelRepository
import tech.medo.runtimeprovisioning.runtimeinfrastructureaccessview.toReadModel

@Repository
class JpaRuntimeInfrastructureAccessViewReadModelRepository(
    private val jpaRepository: SpringDataRuntimeInfrastructureAccessViewReadModelRepository,
    private val accessPolicyFilter: ReadModelAccessPolicyFilter,
    private val queryService: RuntimeInfrastructureAccessViewReadModelQueryService
) : RuntimeInfrastructureAccessViewReadModelRepository {
    override fun findAll(pageable: Pageable): Page<RuntimeInfrastructureAccessViewReadModel> =
        findAllByCriteria(null, pageable)

    override fun findAllByCriteria(criteria: RuntimeInfrastructureAccessViewReadModelCriteria?, pageable: Pageable): Page<RuntimeInfrastructureAccessViewReadModel> =
        jpaRepository.findAll(queryService.createSpecification(criteria).and(accessSpecification()), pageable).map { it.toProjection().toReadModel() }

    override fun findById(id: UUID): RuntimeInfrastructureAccessViewReadModel? =
        jpaRepository.findById(id).map { it.toProjection().toReadModel() }.orElse(null)

    override fun findByIdWithAccessPolicy(id: UUID): RuntimeInfrastructureAccessViewReadModel? =
        jpaRepository.findOne(idSpecification(id).and(accessSpecification())).map { it.toProjection().toReadModel() }.orElse(null)

    override fun findProjectionById(id: UUID): RuntimeInfrastructureAccessViewReadModelProjection? =
        jpaRepository.findById(id).map { it.toProjection() }.orElse(null)

    override fun save(projection: RuntimeInfrastructureAccessViewReadModelProjection) {
        jpaRepository.save(projection.toEntity())
    }

    private fun idSpecification(id: UUID): Specification<RuntimeInfrastructureAccessViewReadModelEntity> =
        Specification { root, _, criteriaBuilder ->
            criteriaBuilder.equal(root.get<UUID>("runtimeInfrastructureId"), id)
        }

    private fun accessSpecification(): Specification<RuntimeInfrastructureAccessViewReadModelEntity> =
        accessPolicyFilter.specification(
            contextName = "RuntimeProvisioning",
            readModelName = "RuntimeInfrastructureAccessView",
            policy = ReadModelAccessPolicy(name = null, fields = emptyList(), rules = listOf())
        )

    private fun RuntimeInfrastructureAccessViewReadModelEntity.toProjection(): RuntimeInfrastructureAccessViewReadModelProjection =
        RuntimeInfrastructureAccessViewReadModelProjection().also {
            it.runtimeInfrastructureId = this@toProjection.runtimeInfrastructureId
            it.organizationId = this@toProjection.organizationId
            it.runtimeInstallationPlanId = this@toProjection.runtimeInstallationPlanId
            it.runtimeInfrastructurePackageId = this@toProjection.runtimeInfrastructurePackageId
            it.runtimeInfrastructurePackageName = this@toProjection.runtimeInfrastructurePackageName
            it.runtimeInfrastructurePackageVersion = this@toProjection.runtimeInfrastructurePackageVersion
            it.organizationName = this@toProjection.organizationName
            it.runtimeName = this@toProjection.runtimeName
            it.runtimeEnvironmentType = this@toProjection.runtimeEnvironmentType
            it.agentInstallMode = this@toProjection.agentInstallMode
            it.expectedNodeCount = this@toProjection.expectedNodeCount
            it.runtimeAgentId = this@toProjection.runtimeAgentId
            it.runtimeAgentVersion = this@toProjection.runtimeAgentVersion
            it.infrastructurePreparedAt = this@toProjection.infrastructurePreparedAt
            it.preparedNodeCount = this@toProjection.preparedNodeCount
            it.infrastructureVerifiedAt = this@toProjection.infrastructureVerifiedAt
            it.infrastructureVerificationFailedAt = this@toProjection.infrastructureVerificationFailedAt
            it.infrastructureVerificationFailureReason = this@toProjection.infrastructureVerificationFailureReason
            it.agentReadyAt = this@toProjection.agentReadyAt
            it.agentDeploymentFailedAt = this@toProjection.agentDeploymentFailedAt
            it.agentDeploymentFailureReason = this@toProjection.agentDeploymentFailureReason
            it.agentDeploymentRetryFailedAt = this@toProjection.agentDeploymentRetryFailedAt
            it.agentDeploymentRetryFailureReason = this@toProjection.agentDeploymentRetryFailureReason
            it.connectedAt = this@toProjection.connectedAt
            it.state = this@toProjection.state
            it.projectionUpdatedAt = this@toProjection.projectionUpdatedAt
            it.userId = this@toProjection.userId
            it.sessionId = this@toProjection.sessionId
            it.correlationId = this@toProjection.correlationId
            it.causationId = this@toProjection.causationId
            it.traceId = this@toProjection.traceId
            it.tenantId = this@toProjection.tenantId
        }

    private fun RuntimeInfrastructureAccessViewReadModelProjection.toEntity(): RuntimeInfrastructureAccessViewReadModelEntity =
        RuntimeInfrastructureAccessViewReadModelEntity().also {
            it.runtimeInfrastructureId = this@toEntity.runtimeInfrastructureId
            it.organizationId = this@toEntity.organizationId
            it.runtimeInstallationPlanId = this@toEntity.runtimeInstallationPlanId
            it.runtimeInfrastructurePackageId = this@toEntity.runtimeInfrastructurePackageId
            it.runtimeInfrastructurePackageName = this@toEntity.runtimeInfrastructurePackageName
            it.runtimeInfrastructurePackageVersion = this@toEntity.runtimeInfrastructurePackageVersion
            it.organizationName = this@toEntity.organizationName
            it.runtimeName = this@toEntity.runtimeName
            it.runtimeEnvironmentType = this@toEntity.runtimeEnvironmentType
            it.agentInstallMode = this@toEntity.agentInstallMode
            it.expectedNodeCount = this@toEntity.expectedNodeCount
            it.runtimeAgentId = this@toEntity.runtimeAgentId
            it.runtimeAgentVersion = this@toEntity.runtimeAgentVersion
            it.infrastructurePreparedAt = this@toEntity.infrastructurePreparedAt
            it.preparedNodeCount = this@toEntity.preparedNodeCount
            it.infrastructureVerifiedAt = this@toEntity.infrastructureVerifiedAt
            it.infrastructureVerificationFailedAt = this@toEntity.infrastructureVerificationFailedAt
            it.infrastructureVerificationFailureReason = this@toEntity.infrastructureVerificationFailureReason
            it.agentReadyAt = this@toEntity.agentReadyAt
            it.agentDeploymentFailedAt = this@toEntity.agentDeploymentFailedAt
            it.agentDeploymentFailureReason = this@toEntity.agentDeploymentFailureReason
            it.agentDeploymentRetryFailedAt = this@toEntity.agentDeploymentRetryFailedAt
            it.agentDeploymentRetryFailureReason = this@toEntity.agentDeploymentRetryFailureReason
            it.connectedAt = this@toEntity.connectedAt
            it.state = this@toEntity.state
            it.projectionUpdatedAt = this@toEntity.projectionUpdatedAt
            it.userId = this@toEntity.userId
            it.sessionId = this@toEntity.sessionId
            it.correlationId = this@toEntity.correlationId
            it.causationId = this@toEntity.causationId
            it.traceId = this@toEntity.traceId
            it.tenantId = this@toEntity.tenantId
        }
        }
