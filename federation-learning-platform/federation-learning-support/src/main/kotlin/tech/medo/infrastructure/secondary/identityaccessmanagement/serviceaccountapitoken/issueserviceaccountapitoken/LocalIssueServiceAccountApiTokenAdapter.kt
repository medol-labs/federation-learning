package tech.medo.infrastructure.secondary.identityaccessmanagement.serviceaccountapitoken.issueserviceaccountapitoken

import java.security.MessageDigest
import java.time.Instant
import javax.crypto.spec.SecretKeySpec
import com.nimbusds.jose.jwk.source.ImmutableSecret
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import org.springframework.stereotype.Component
import tech.medo.identityaccessmanagement.issueserviceaccountapitoken.IssueServiceAccountApiTokenInput
import tech.medo.identityaccessmanagement.issueserviceaccountapitoken.IssueServiceAccountApiTokenResult
import tech.medo.identityaccessmanagement.issueserviceaccountapitoken.IssueServiceAccountApiTokenService
import tech.medo.iam.infrastructure.security.AuthIdentityRepository
import tech.medo.shared.security.MedolSecurityProperties

@Component
class LocalIssueServiceAccountApiTokenAdapter(
    private val properties: MedolSecurityProperties,
    private val identities: AuthIdentityRepository,
) : IssueServiceAccountApiTokenService {
    private val jwtEncoder: JwtEncoder by lazy {
        NimbusJwtEncoder(
            ImmutableSecret(
                SecretKeySpec(
                    properties.jwtSecret.toByteArray(Charsets.UTF_8),
                    "HmacSHA256",
                ),
            ),
        )
    }

    override fun supports(input: IssueServiceAccountApiTokenInput): Boolean = true

    override fun execute(input: IssueServiceAccountApiTokenInput): IssueServiceAccountApiTokenResult {
        val user = identities.findForServiceAccount(input.userAccountId)
            ?: error("Service account user was not found: ${input.userAccountId}.")
        require(user.active) {
            "Service account user must be active."
        }

        val roles = user.roles.sorted()
        require(SERVICE_ACCOUNT_ROLE in roles) {
            "API tokens can only be issued for users with SERVICE_ACCOUNT role."
        }

        val permissions = user.permissions.sorted()
        val issuedAt = Instant.now()
        val tokenPrefix = "medol_sat_${input.apiTokenId.toString().take(8)}"
        val apiToken = encodeJwt(
            input = input,
            username = user.username,
            tokenPrefix = tokenPrefix,
            issuedAt = issuedAt,
            roles = roles,
            permissions = permissions,
        )

        return IssueServiceAccountApiTokenResult.Succeeded(
            username = user.username,
            tokenPrefix = tokenPrefix,
            tokenDigest = "sha256:${sha256Hex(apiToken)}",
            issuedAt = issuedAt.toString(),
            roles = roles,
            permissions = permissions,
            apiToken = apiToken,
        )
    }

    private fun encodeJwt(
        input: IssueServiceAccountApiTokenInput,
        username: String,
        tokenPrefix: String,
        issuedAt: Instant,
        roles: List<String>,
        permissions: List<String>,
    ): String {
        val claims = JwtClaimsSet.builder()
            .subject(input.userAccountId.toString())
            .issuedAt(issuedAt)
            .claim("username", username)
            .claim("roles", roles)
            .claim("permissions", permissions)
            .claim("provider", "service-account")
            .claim("apiTokenId", input.apiTokenId.toString())
            .claim("tokenName", input.tokenName)
            .claim("tokenPrefix", tokenPrefix)
            .build()
        val header = JwsHeader.with(MacAlgorithm.HS256).build()
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).tokenValue
    }

    private fun sha256Hex(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    companion object {
        private const val SERVICE_ACCOUNT_ROLE = "SERVICE_ACCOUNT"
    }
}
