package tech.medo.iam.infrastructure.security

import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate

@SpringBootTest(properties = [
    "spring.docker.compose.enabled=false",
    "spring.flyway.enabled=false",
    "spring.datasource.url=jdbc:h2:mem:iam-query-test;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "axon.axonserver.enabled=false",
    "axon.axonserver.event-store.enabled=false",
    "axon.update-check.disabled=true",
    "medol.axon.event-storage=inmemory",
])
class BuiltinReadModelAuthIdentityRepositoryTest(
    @Autowired private val identities: AuthIdentityRepository,
    @Autowired private val jdbc: JdbcTemplate,
) {
    @Test
    fun ranksMatchingAccountsAndReturnsAllDistinctGrants() {
        val selectedId = UUID.randomUUID()
        val activeWithoutRole = UUID.randomUUID()
        val inactiveWithRole = UUID.randomUUID()
        jdbc.batchUpdate(
            "insert into user_account_catalog (user_account_id, username, provider_subject, active) values (?, ?, ?, ?)",
            listOf(
                arrayOf<Any>(inactiveWithRole, "a-inactive", "shared-subject", false),
                arrayOf<Any>(activeWithoutRole, "a-unassigned", "shared-subject", true),
                arrayOf<Any>(selectedId, "b-assigned", "shared-subject", true),
            ),
        )
        val expectedRoles = (1..1005).map { "actor-$it" }.toSet() + "SERVICE_ACCOUNT"
        jdbc.batchUpdate(
            "insert into user_role_assignment_catalog (user_account_id, role_code) values (?, ?)",
            expectedRoles.map { arrayOf<Any>(selectedId, it) } + listOf(arrayOf<Any>(inactiveWithRole, "unrelated")),
        )
        val expectedPermissions = (1..1005).map { "read:$it" }.toSet()
        jdbc.batchUpdate(
            "insert into role_permission_grant_catalog (role_code, permission_code) values (?, ?)",
            expectedPermissions.map { arrayOf<Any>("actor-1", it) } +
                listOf(arrayOf<Any>("actor-2", "read:1"), arrayOf<Any>("unrelated", "unrelated:read")),
        )

        val identity = requireNotNull(identities.findBySubject("shared-subject"))
        assertEquals(selectedId, identity.id)
        assertEquals(expectedRoles, identity.roles)
        assertEquals(expectedPermissions, identity.permissions)
        assertEquals(identity, identities.findByUsername("b-assigned"))
        assertEquals(identity, identities.findForServiceAccount(selectedId))
        assertTrue(identities.hasUserWithRole("service_account"))
        assertFalse(identities.hasUserWithRole("absent"))
    }
}
