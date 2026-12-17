package tech.medo.infrastructure.secondary.runtimeagentoperations.evaluation

import com.fasterxml.jackson.databind.JsonNode
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.client.RestClient
import org.springframework.web.server.ResponseStatusException
import tech.medo.shared.security.InternalTokenAuthenticationFilter
import tech.medo.shared.security.MedolSecurityProperties
import java.security.MessageDigest

@RestController
class ParticipantEvaluationResource(
    private val security: MedolSecurityProperties,
    @Value("\${runtime-agent.evaluation.endpoint:}") private val endpoint: String
) {
    private val engine = RestClient.create()

    @PostMapping("/internal/evaluations/participant")
    fun evaluate(
        @RequestHeader(InternalTokenAuthenticationFilter.INTERNAL_TOKEN_HEADER, required = false) token: String?,
        @RequestBody request: JsonNode
    ): JsonNode {
        val expected = security.internalToken.trim()
        if (expected.isEmpty() || !MessageDigest.isEqual(expected.toByteArray(), token.orEmpty().toByteArray())) {
            throw ResponseStatusException(HttpStatus.UNAUTHORIZED)
        }
        if (endpoint.isBlank()) throw ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No evaluation engine configured")
        val result = requireNotNull(engine.post().uri(endpoint.trimEnd('/') + "/evaluations/participant")
            .body(request).retrieve().body(JsonNode::class.java))
        require(result.required("runtimeId") == request.required("runtimeId"))
        return result
    }
}
