package tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.preparehomomorphicencryptioncontext

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import java.util.UUID

@Component
class SessionCustodyClient(
    @Value("\${secure-aggregation.key-service-url:}") private val endpoint: String,
    @Value("\${secure-aggregation.key-service-token:}") private val token: String
) {
    private fun uri(session: UUID, action: String): String {
        check(endpoint.startsWith("https://") && token.isNotBlank()) { "Trusted HTTPS custody endpoint required" }
        return "${endpoint.trimEnd('/')}/sessions/$session/$action"
    }
    fun verify(session: UUID, round: UUID, runtime: UUID, digest: String) {
        val receipt = RestClient.create().get().uri(uri(session, "updates/$runtime"))
            .headers { it.setBearerAuth(token) }.retrieve().body(CustodyReceipt::class.java)
        require(receipt != null && receipt.sessionId == session && receipt.roundId == round &&
            receipt.runtimeId == runtime && receipt.sha256 == digest.removePrefix("sha256:")) {
            "Submitted ciphertext differs from the enrolled participant's receipt."
        }
    }
    fun complete(session: UUID): String =
        requireNotNull(RestClient.create().post().uri(uri(session, "complete")).headers { it.setBearerAuth(token) }
            .retrieve().body(com.fasterxml.jackson.databind.JsonNode::class.java)).path("sha256").asText()

    fun retire(job: UUID) {
        check(endpoint.startsWith("https://") && token.isNotBlank()) { "Trusted HTTPS custody endpoint required" }
        RestClient.create().post().uri("${endpoint.trimEnd('/')}/jobs/$job/retire")
            .headers { it.setBearerAuth(token) }.retrieve().toBodilessEntity()
    }
}

data class CustodyReceipt(val sessionId: UUID, val roundId: UUID, val runtimeId: UUID, val sha256: String)
