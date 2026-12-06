package tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.preparehomomorphicencryptioncontext

import org.springframework.beans.factory.annotation.Value
import org.springframework.web.client.RestClient
import org.springframework.stereotype.Component
import tech.medo.secureaggregation.preparehomomorphicencryptioncontext.PrepareHomomorphicEncryptionContextInput
import tech.medo.secureaggregation.preparehomomorphicencryptioncontext.PrepareHomomorphicEncryptionContextResult
import tech.medo.secureaggregation.preparehomomorphicencryptioncontext.PrepareHomomorphicEncryptionContextService

@Component
class LocalPrepareHomomorphicEncryptionContextAdapter(
    @Value("\${secure-aggregation.key-service-url:}") private val endpoint: String,
    @Value("\${secure-aggregation.key-service-token:}") private val token: String
) : PrepareHomomorphicEncryptionContextService {

    override fun supports(input: PrepareHomomorphicEncryptionContextInput): Boolean = true

    override fun execute(input: PrepareHomomorphicEncryptionContextInput): PrepareHomomorphicEncryptionContextResult {
        check(endpoint.startsWith("https://") && token.isNotBlank()) { "Trusted HTTPS Paillier key custody service is required." }
        val uri = "${endpoint.trimEnd('/')}/sessions/${input.secureAggregationSessionId}/public-key"
        val policy = mapOf("trainingJobId" to input.trainingJobId, "roundId" to input.roundId, "runtimeIds" to input.selectedRuntimeIds,
            "minimumParticipants" to input.minimumNodesPerRound)
        val publicKey = checkNotNull(RestClient.create().put().uri(uri)
            .headers { it.setBearerAuth(token) }.body(policy).retrieve().body(PublicKeyDescriptor::class.java))
        val expectedFingerprint = java.security.MessageDigest.getInstance("SHA-256")
            .digest(publicKey.modulus.toByteArray(Charsets.US_ASCII)).joinToString("") { "%02x".format(it) }
        require(publicKey.sessionId == input.secureAggregationSessionId.toString() &&
            publicKey.fingerprint == expectedFingerprint && publicKey.modulus.toBigInteger().bitLength() >= 3072
        ) { "Invalid key service response" }
        return PrepareHomomorphicEncryptionContextResult.Succeeded(
            encryptionScheme = "PAILLIER",
            publicKeyVersion = publicKey.fingerprint,
            publicKeyRef = uri,
            encryptedParameterScale = 1000000
        )
    }
}

data class PublicKeyDescriptor(val sessionId: String, val fingerprint: String, val modulus: String)
