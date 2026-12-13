package tech.medo.shared.security

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.web.filter.CorsFilter

class MedolCorsConfigurationTest {
    @ParameterizedTest
    @ValueSource(strings = ["https://new-console.example.test", "http://192.168.1.25:31082"])
    fun `accepts preflight from arbitrary browser origins with credentials`(origin: String) {
        val request = MockHttpServletRequest("OPTIONS", "/api/auth/login").apply {
            addHeader("Origin", origin)
            addHeader("Access-Control-Request-Method", "POST")
            addHeader("Access-Control-Request-Headers", "Authorization,Content-Type")
        }
        val response = MockHttpServletResponse()
        val filter = CorsFilter(MedolSecurityConfiguration().medolCorsConfigurationSource())

        filter.doFilter(request, response) { _, _ -> error("Preflight should complete in the CORS filter") }

        assertThat(response.status).isEqualTo(200)
        assertThat(response.getHeader("Access-Control-Allow-Origin")).isEqualTo(origin)
        assertThat(response.getHeader("Access-Control-Allow-Credentials")).isEqualTo("true")
        assertThat(response.getHeader("Access-Control-Allow-Methods")).contains("POST")
    }
}
