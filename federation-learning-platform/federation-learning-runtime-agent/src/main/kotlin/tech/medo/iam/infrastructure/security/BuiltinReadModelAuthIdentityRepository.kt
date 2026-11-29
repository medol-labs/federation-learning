package tech.medo.iam.infrastructure.security

import jakarta.persistence.EntityManager
import jakarta.persistence.TypedQuery
import java.util.Locale
import java.util.UUID
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import tech.medo.identityaccessmanagement.infrastructure.secondary.persistence.useraccountcatalogreadmodel.UserAccountCatalogReadModelEntity

@Repository
@Transactional(readOnly = true)
@ConditionalOnMissingBean(
    value = [AuthIdentityRepository::class],
    ignored = [BuiltinReadModelAuthIdentityRepository::class],
)
class BuiltinReadModelAuthIdentityRepository(
    private val entityManager: EntityManager,
) : AuthIdentityRepository {
    override fun findByUsername(username: String): AuthIdentity? = findBest("username", username)

    override fun findBySubject(subject: String): AuthIdentity? = findBest("providerSubject", subject)

    override fun findById(id: UUID): AuthIdentity? =
        accountById(id)?.let { account -> account.username?.let { account.toIdentity(it) } }

    override fun findForServiceAccount(id: UUID): AuthIdentity? =
        accountById(id)?.let { it.toIdentity(it.username ?: id.toString()) }

    override fun hasUserWithRole(roleCode: String): Boolean =
        entityManager.createQuery(
            "select 1 from UserRoleAssignmentCatalogReadModelEntity assignment " +
                "where upper(assignment.roleCode) = :roleCode",
            Int::class.javaObjectType,
        ).forTenant()
            .setParameter("roleCode", roleCode.uppercase(Locale.ROOT))
            .setMaxResults(1)
            .resultList.isNotEmpty()

    private fun accountById(id: UUID): UserAccountCatalogReadModelEntity? =
        entityManager.createQuery(
            "select account from UserAccountCatalogReadModelEntity account " +
                "where account.userAccountId = :id",
            UserAccountCatalogReadModelEntity::class.java,
        ).forTenant().setParameter("id", id).setMaxResults(1).resultList.firstOrNull()

    private fun findBest(field: String, value: String): AuthIdentity? =
        entityManager.createQuery(
            """
            select account from UserAccountCatalogReadModelEntity account
            where account.$field = :value and account.username is not null
            order by case when account.active = true then 0 else 1 end,
                case when exists (
                    select 1 from UserRoleAssignmentCatalogReadModelEntity assignment
                    where assignment.userAccountId = account.userAccountId
                      and trim(assignment.roleCode) <> ''
                ) then 0 else 1 end,
                account.username, account.userAccountId
            """,
            UserAccountCatalogReadModelEntity::class.java,
        ).forTenant()
            .setParameter("value", value)
            .setMaxResults(1)
            .resultList.firstOrNull()
            ?.let { it.toIdentity(requireNotNull(it.username)) }

    private fun UserAccountCatalogReadModelEntity.toIdentity(loginName: String): AuthIdentity {
        val id = requireNotNull(userAccountId)
        val roles = entityManager.createQuery(
            """
            select distinct assignment.roleCode from UserRoleAssignmentCatalogReadModelEntity assignment
            where assignment.userAccountId = :id and trim(assignment.roleCode) <> ''
            """,
            String::class.java,
        ).forTenant().setParameter("id", id).resultList.toSet()

        val permissions = entityManager.createQuery(
            """
            select distinct grantRow.permissionCode from RolePermissionGrantCatalogReadModelEntity grantRow
            where trim(grantRow.permissionCode) <> '' and exists (
                select 1 from UserRoleAssignmentCatalogReadModelEntity assignment
                where assignment.userAccountId = :id and assignment.roleCode = grantRow.roleCode
                  and trim(assignment.roleCode) <> ''
            )
            """,
            String::class.java,
        ).forTenant().setParameter("id", id).resultList.toSet()

        return AuthIdentity(
            id, loginName, providerSubject, passwordHash, null, active == true, roles, permissions,
            displayName, contactEmail,
        )
    }

    private fun <T> TypedQuery<T>.forTenant(): TypedQuery<T> =
        this
}
