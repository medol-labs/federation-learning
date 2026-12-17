package tech.medo.infrastructure.secondary.runtimeagentoperations.evaluation

import com.fasterxml.jackson.databind.ObjectMapper
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.web.server.ResponseStatusException
import tech.medo.shared.security.MedolSecurityProperties

class ParticipantEvaluationResourceTest {
    private val request = ObjectMapper().readTree("""{"runtimeId":"a"}""")
    private val security = MedolSecurityProperties(internalToken = "test")

    @Test
    fun rejectsMissingTokenAndMissingEngine() {
        val resource = ParticipantEvaluationResource(security, "")
        assertEquals(401, assertThrows(ResponseStatusException::class.java) { resource.evaluate(null, request) }.statusCode.value())
        assertEquals(503, assertThrows(ResponseStatusException::class.java) { resource.evaluate("test", request) }.statusCode.value())
    }

    @Test
    fun forwardsWithoutPlatformToken() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/evaluations/participant") { exchange ->
            val bytes = exchange.requestBody.readBytes()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(if ("X-MEDOL-INTERNAL-TOKEN" in exchange.requestHeaders) 400 else 200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            val resource = ParticipantEvaluationResource(security, "http://127.0.0.1:${server.address.port}")
            assertEquals(request, resource.evaluate("test", request))
        } finally {
            server.stop(0)
        }
    }
}
