package tech.medo.infrastructure.secondary.identityaccessmanagement.serviceaccountapitoken.issueserviceaccountapitoken

import java.util.UUID
import javax.crypto.spec.SecretKeySpec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import tech.medo.identityaccessmanagement.issueserviceaccountapitoken.IssueServiceAccountApiTokenInput
import tech.medo.identityaccessmanagement.issueserviceaccountapitoken.IssueServiceAccountApiTokenResult
import tech.medo.iam.infrastructure.security.AuthIdentity
import tech.medo.iam.infrastructure.security.AuthIdentityRepository
import tech.medo.shared.security.MedolSecurityProperties

class LocalIssueServiceAccountApiTokenAdapterTest {
    @Test
    fun issuesLongLivedJwtForServiceAccount() {
        val userAccountId = UUID.randomUUID()
        val properties = MedolSecurityProperties(jwtSecret = "test-secret-test-secret-test-secret")
        val adapter = LocalIssueServiceAccountApiTokenAdapter(
            properties = properties,
            identities = identities(
                userAccountId, "dictionary-sync-service",
                setOf("SERVICE_ACCOUNT", "DictionaryInitializer"),
                setOf("register_dictionary:execute"),
            ),
        )

        val result = adapter.execute(
            IssueServiceAccountApiTokenInput(
                apiTokenId = UUID.randomUUID(),
                userAccountId = userAccountId,
                tokenName = "dictionary init",
            ),
        ) as IssueServiceAccountApiTokenResult.Succeeded
        val jwt = decoder(properties).decode(result.apiToken)

        assertEquals("dictionary-sync-service", result.username)
        assertTrue(result.tokenPrefix.startsWith("medol_sat_"))
        assertTrue(result.tokenDigest.startsWith("sha256:"))
        assertEquals(userAccountId.toString(), jwt.subject)
        assertEquals("service-account", jwt.getClaimAsString("provider"))
        assertEquals("dictionary-sync-service", jwt.getClaimAsString("username"))
        assertTrue(result.roles.contains("SERVICE_ACCOUNT"))
        assertTrue(result.permissions.contains("register_dictionary:execute"))
        assertFalse(jwt.hasClaim("exp"))
    }

    @Test
    fun rejectsNormalUserWithoutServiceAccountRole() {
        val userAccountId = UUID.randomUUID()
        val adapter = LocalIssueServiceAccountApiTokenAdapter(
            properties = MedolSecurityProperties(jwtSecret = "test-secret-test-secret-test-secret"),
            identities = identities(userAccountId, "normal-user", setOf("DictionaryInitializer")),
        )

        assertThrows(IllegalArgumentException::class.java) {
            adapter.execute(
                IssueServiceAccountApiTokenInput(
                    apiTokenId = UUID.randomUUID(),
                    userAccountId = userAccountId,
                    tokenName = "dictionary init",
                ),
            )
        }
    }

    private fun decoder(properties: MedolSecurityProperties) =
        NimbusJwtDecoder
            .withSecretKey(SecretKeySpec(properties.jwtSecret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
            .macAlgorithm(MacAlgorithm.HS256)
            .build()

    private fun identities(
        id: UUID,
        username: String,
        roles: Set<String>,
        permissions: Set<String> = emptySet(),
    ): AuthIdentityRepository = object : AuthIdentityRepository {
        private val account = AuthIdentity(id, username, null, null, null, true, roles, permissions)

        override fun findByUsername(username: String): AuthIdentity? = null
        override fun findBySubject(subject: String): AuthIdentity? = null
        override fun findById(id: UUID): AuthIdentity? = account.takeIf { it.id == id }
        override fun hasUserWithRole(roleCode: String): Boolean = roleCode in roles
    }
}
