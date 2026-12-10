package tech.medo.federationmanagement.infrastructure.secondary.persistence.federationoverviewreadmodel

import org.springframework.data.jpa.domain.Specification
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Repository

import java.util.UUID;
import tech.medo.federationmanagement.domain.states.FederationStateEnum;

import tech.medo.shared.application.access.ReadModelAccessPolicy
import tech.medo.shared.application.access.ReadModelAccessRule
import tech.medo.shared.application.access.ReadModelAccessPolicyFilter
import tech.medo.federationmanagement.federationoverview.FederationOverviewReadModel
import tech.medo.federationmanagement.federationoverview.FederationOverviewReadModelCriteria
import tech.medo.federationmanagement.federationoverview.FederationOverviewReadModelProjection
import tech.medo.federationmanagement.federationoverview.FederationOverviewReadModelRepository
import tech.medo.federationmanagement.federationoverview.toReadModel

@Repository
class JpaFederationOverviewReadModelRepository(
    private val jpaRepository: SpringDataFederationOverviewReadModelRepository,
    private val accessPolicyFilter: ReadModelAccessPolicyFilter,
    private val queryService: FederationOverviewReadModelQueryService
) : FederationOverviewReadModelRepository {
    override fun findAll(pageable: Pageable): Page<FederationOverviewReadModel> =
        findAllByCriteria(null, pageable)

    override fun findAllByCriteria(criteria: FederationOverviewReadModelCriteria?, pageable: Pageable): Page<FederationOverviewReadModel> =
        jpaRepository.findAll(queryService.createSpecification(criteria).and(accessSpecification()), pageable).map { it.toProjection().toReadModel() }

    override fun findById(id: UUID): FederationOverviewReadModel? =
        jpaRepository.findById(id).map { it.toProjection().toReadModel() }.orElse(null)

    override fun findByIdWithAccessPolicy(id: UUID): FederationOverviewReadModel? =
        jpaRepository.findOne(idSpecification(id).and(accessSpecification())).map { it.toProjection().toReadModel() }.orElse(null)

    override fun findProjectionById(id: UUID): FederationOverviewReadModelProjection? =
        jpaRepository.findById(id).map { it.toProjection() }.orElse(null)

    override fun save(projection: FederationOverviewReadModelProjection) {
        jpaRepository.save(projection.toEntity())
    }

    private fun idSpecification(id: UUID): Specification<FederationOverviewReadModelEntity> =
        Specification { root, _, criteriaBuilder ->
            criteriaBuilder.equal(root.get<UUID>("federationId"), id)
        }

    private fun accessSpecification(): Specification<FederationOverviewReadModelEntity> =
        accessPolicyFilter.specification(
            contextName = "FederationManagement",
            readModelName = "FederationOverview",
            policy = ReadModelAccessPolicy(name = null, fields = emptyList(), rules = listOf())
        )

    private fun FederationOverviewReadModelEntity.toProjection(): FederationOverviewReadModelProjection =
        FederationOverviewReadModelProjection().also {
            it.federationId = this@toProjection.federationId
            it.federationName = this@toProjection.federationName
            it.state = this@toProjection.state
            it.minimumParticipantCount = this@toProjection.minimumParticipantCount
            it.activeMemberCount = this@toProjection.activeMemberCount
            it.pendingInvitationCount = this@toProjection.pendingInvitationCount
            it.activeRuntimeCount = this@toProjection.activeRuntimeCount
            it.activeTrainingJobCount = this@toProjection.activeTrainingJobCount
            it.projectionUpdatedAt = this@toProjection.projectionUpdatedAt
            it.userId = this@toProjection.userId
            it.sessionId = this@toProjection.sessionId
            it.correlationId = this@toProjection.correlationId
            it.causationId = this@toProjection.causationId
            it.traceId = this@toProjection.traceId
            it.tenantId = this@toProjection.tenantId
        }

    private fun FederationOverviewReadModelProjection.toEntity(): FederationOverviewReadModelEntity =
        FederationOverviewReadModelEntity().also {
            it.federationId = this@toEntity.federationId
            it.federationName = this@toEntity.federationName
            it.state = this@toEntity.state
            it.minimumParticipantCount = this@toEntity.minimumParticipantCount
            it.activeMemberCount = this@toEntity.activeMemberCount
            it.pendingInvitationCount = this@toEntity.pendingInvitationCount
            it.activeRuntimeCount = this@toEntity.activeRuntimeCount
            it.activeTrainingJobCount = this@toEntity.activeTrainingJobCount
            it.projectionUpdatedAt = this@toEntity.projectionUpdatedAt
            it.userId = this@toEntity.userId
            it.sessionId = this@toEntity.sessionId
            it.correlationId = this@toEntity.correlationId
            it.causationId = this@toEntity.causationId
            it.traceId = this@toEntity.traceId
            it.tenantId = this@toEntity.tenantId
        }
        }
