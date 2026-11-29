package tech.medo.identityaccessmanagement.useraccountcatalogs

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import tech.medo.shared.application.metadata.MetadataProjection
import java.util.UUID
import tech.medo.identityaccessmanagement.domain.states.UserAccountStateEnum
import java.time.LocalDateTime
import tech.jhipster.service.filter.BooleanFilter
import tech.jhipster.service.filter.Filter
import tech.jhipster.service.filter.RangeFilter
import tech.jhipster.service.filter.StringFilter


class UserAccountCatalogReadModelQuery

class UserAccountCatalogReadModelCriteria {
    var userAccountId: StringFilter? = null
    var username: StringFilter? = null
    var displayName: StringFilter? = null
    var contactEmail: StringFilter? = null
    var providerSubject: StringFilter? = null
    var userSource: StringFilter? = null
    var active: BooleanFilter? = null
    var state: Filter<UserAccountStateEnum>? = null
    var projectionUpdatedAt: RangeFilter<LocalDateTime>? = null
}


class UserAccountCatalogReadModelProjection : MetadataProjection {
    var userAccountId: UUID? = null
    var username: String? = null
    var displayName: String? = null
    var contactEmail: String? = null
    var providerSubject: String? = null
    var userSource: String? = null
    var passwordHash: String? = null
    var active: Boolean? = null
    var state: UserAccountStateEnum? = null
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

fun UserAccountCatalogReadModelProjection.toReadModel(): UserAccountCatalogReadModel =
    UserAccountCatalogReadModel(
    userAccountId = userAccountId,
    username = username,
    displayName = displayName,
    contactEmail = contactEmail,
    providerSubject = providerSubject,
    userSource = userSource,
    active = active,
    state = state,
    projectionUpdatedAt = projectionUpdatedAt,
    userId = userId,
    sessionId = sessionId,
    correlationId = correlationId,
    causationId = causationId,
    traceId = traceId,
    tenantId = tenantId
    )

interface UserAccountCatalogReadModelRepository {
    fun findAll(pageable: Pageable): Page<UserAccountCatalogReadModel>
    fun findAllByCriteria(criteria: UserAccountCatalogReadModelCriteria?, pageable: Pageable): Page<UserAccountCatalogReadModel>
    fun findById(id: UUID): UserAccountCatalogReadModel?
    fun findByIdWithAccessPolicy(id: UUID): UserAccountCatalogReadModel?
    fun findProjectionById(id: UUID): UserAccountCatalogReadModelProjection?
    fun save(projection: UserAccountCatalogReadModelProjection)
}

data class UserAccountCatalogReadModel(
    val userAccountId: UUID?,
    val username: String?,
    val displayName: String?,
    val contactEmail: String?,
    val providerSubject: String?,
    val userSource: String?,
    val active: Boolean?,
    val state: UserAccountStateEnum?,
    val projectionUpdatedAt: LocalDateTime? = null,
    val userId: String? = null,
    val sessionId: String? = null,
    val correlationId: String? = null,
    val causationId: String? = null,
    val traceId: String? = null,
    val tenantId: String? = null
)
