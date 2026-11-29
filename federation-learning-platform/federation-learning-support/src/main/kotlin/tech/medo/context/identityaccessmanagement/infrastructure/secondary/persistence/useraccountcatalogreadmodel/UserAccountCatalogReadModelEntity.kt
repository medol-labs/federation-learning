package tech.medo.identityaccessmanagement.infrastructure.secondary.persistence.useraccountcatalogreadmodel

import jakarta.persistence.Entity
import jakarta.persistence.Column
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Table

import tech.medo.shared.application.metadata.MetadataProjection
import java.util.UUID
import tech.medo.identityaccessmanagement.domain.states.UserAccountStateEnum
import java.time.LocalDateTime

@Entity
@Table(name = "user_account_catalog")
class UserAccountCatalogReadModelEntity : MetadataProjection {
    @Id
    var userAccountId: UUID? = null
    var username: String? = null
    var displayName: String? = null
    var contactEmail: String? = null
    var providerSubject: String? = null
    var userSource: String? = null
    var passwordHash: String? = null
    var active: Boolean? = null
    @Enumerated(EnumType.STRING)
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
