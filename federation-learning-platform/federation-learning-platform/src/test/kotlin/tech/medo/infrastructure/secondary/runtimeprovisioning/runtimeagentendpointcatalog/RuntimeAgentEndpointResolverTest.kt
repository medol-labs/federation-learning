package tech.medo.infrastructure.secondary.runtimeprovisioning.runtimeagentendpointcatalog

import java.time.LocalDateTime
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate

@SpringBootTest(properties = [
    "spring.docker.compose.enabled=false",
    "spring.flyway.enabled=false",
    "spring.datasource.url=jdbc:h2:mem:runtime-endpoint-query;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "axon.axonserver.enabled=false",
    "axon.axonserver.event-store.enabled=false",
    "axon.update-check.disabled=true",
    "medol.axon.event-storage=inmemory",
])
class RuntimeAgentEndpointResolverTest(
    @Autowired private val resolver: RuntimeAgentEndpointResolver,
    @Autowired private val jdbc: JdbcTemplate,
) {
    @Test
    fun skipsBlankAndDisconnectedEndpointsBeforeLimitingTheQuery() {
        val runtime = UUID.randomUUID()
        val now = LocalDateTime.of(2026, 1, 1, 12, 0)
        jdbc.batchUpdate(
            """insert into runtime_agent_endpoint_catalog_entity
                (runtime_agent_id, runtime_id, runtime_agent_endpoint, connection_status, connected_at)
                values (?, ?, ?, ?, ?)""",
            listOf(
                arrayOf<Any?>(UUID.randomUUID(), runtime, "   ", "Connected", now),
                arrayOf<Any?>(UUID.randomUUID(), runtime, "http://offline", "Offline", now.plusMinutes(1)),
                arrayOf<Any?>(UUID.randomUUID(), runtime, " http://connected ", "Connected", now.minusMinutes(1)),
                arrayOf<Any?>(UUID.randomUUID(), runtime, "http://undated", "Connected", null),
                arrayOf<Any?>(UUID.randomUUID(), UUID.randomUUID(), "http://other-runtime", "Connected", now),
            ),
        )

        assertEquals("http://connected", resolver.resolveConnectedEndpoint(runtime))
    }
}
