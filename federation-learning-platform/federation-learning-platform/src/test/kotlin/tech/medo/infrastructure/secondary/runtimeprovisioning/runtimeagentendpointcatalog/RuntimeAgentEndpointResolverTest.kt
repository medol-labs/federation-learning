package tech.medo.infrastructure.secondary.runtimeprovisioning.runtimeagentendpointcatalog

import java.time.LocalDateTime
import java.util.UUID
import org.axonframework.messaging.core.MessageType
import org.axonframework.messaging.eventhandling.GenericEventMessage
import org.junit.jupiter.api.Assertions.assertNull
import tech.medo.runtimegovernance.events.RuntimeIdentityRevokedEvent
import tech.medo.runtimeprovisioning.events.RuntimeConnectionEstablishedEvent
import tech.medo.runtimeprovisioning.runtimeagentendpointcatalog.RuntimeAgentEndpointCatalogReadModelProjectionUpdater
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
    @Autowired private val handler: RuntimeAgentEndpointCatalogEventHandler,
    @Autowired private val directory: RuntimeAgentEndpointCatalogReadModelProjectionUpdater,
    @Autowired private val jdbc: JdbcTemplate,
) {
    @Test
    fun onlyUsesTheActiveIdentitiesBoundAgent() {
        val runtime = UUID.randomUUID()
        val agent = UUID.randomUUID()
        val now = LocalDateTime.of(2026, 1, 1, 12, 0)
        jdbc.batchUpdate(
            """insert into runtime_agent_endpoint_catalog_entity
                (runtime_agent_id, runtime_id, runtime_agent_endpoint, connection_status, connected_at)
                values (?, ?, ?, ?, ?)""",
            listOf(
                arrayOf<Any?>(UUID.randomUUID(), runtime, "   ", "Connected", now),
                arrayOf<Any?>(UUID.randomUUID(), runtime, "http://offline", "Offline", now.plusMinutes(1)),
                arrayOf<Any?>(agent, runtime, " http://connected ", "Connected", now.minusMinutes(1)),
                arrayOf<Any?>(UUID.randomUUID(), runtime, "http://undated", "Connected", null),
                arrayOf<Any?>(UUID.randomUUID(), UUID.randomUUID(), "http://other-runtime", "Connected", now),
            ),
        )

        assertNull(resolver.resolveConnectedEndpoint(runtime))
        jdbc.update("insert into runtime_identity_catalog (runtime_id,runtime_agent_id,identity_status) values (?,?,'Active')", runtime, agent)
        assertEquals("http://connected", resolver.resolveConnectedEndpoint(runtime))
        jdbc.update("update runtime_agent_endpoint_catalog_entity set runtime_id=null where runtime_agent_id=?", agent)
        assertEquals("http://connected", resolver.resolveConnectedEndpoint(runtime))
        jdbc.update("update runtime_identity_catalog set identity_status='Revoked' where runtime_id=?", runtime)
        assertNull(resolver.resolveConnectedEndpoint(runtime))
        jdbc.update("update runtime_agent_endpoint_catalog_entity set runtime_id=? where runtime_agent_id=?", runtime, agent)
        assertNull(resolver.resolveConnectedEndpoint(runtime))
    }

    @Test
    fun revocationCoversOfflineRowsAndCannotBeUndoneByReconnect() {
        val runtime = UUID.randomUUID()
        val agent = UUID.randomUUID()
        val tables = listOf("runtime_agent_endpoint_catalog", "runtime_agent_endpoint_catalog_entity")
        tables.forEach { table ->
            jdbc.update("insert into $table (runtime_agent_id,runtime_id,connection_status) values (?,?,'Offline'),(?,?,'Connected')",
                agent, runtime, UUID.randomUUID(), runtime)
        }
        val revoked = RuntimeIdentityRevokedEvent(runtime, "retired")
        handler.on(revoked)
        directory.update(revoked, GenericEventMessage(MessageType(revoked.javaClass), revoked))
        val connected = RuntimeConnectionEstablishedEvent(
            UUID.randomUUID(), agent, "LOCAL", UUID.randomUUID(), null, "node", "http://node", "LOCAL",
        )
        val message = GenericEventMessage(MessageType(connected.javaClass), connected)
        handler.on(connected, message)
        directory.update(connected, message)
        tables.forEach { table ->
            assertEquals(2, jdbc.queryForObject(
                "select count(*) from $table where runtime_id=? and connection_status='Revoked'", Int::class.java, runtime,
            ))
        }
    }
}
