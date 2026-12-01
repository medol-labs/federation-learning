package tech.medo.infrastructure.secondary.trainingorchestration.traininground.aggregateplainmodelupdates

import java.util.UUID
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.datasource.DriverManagerDataSource

class ParticipantAggregateStoreTest {
    @Test
    fun migrationAndImmutableRuntimeRouting() {
        val jdbc = JdbcTemplate(DriverManagerDataSource("jdbc:h2:mem:${UUID.randomUUID()};MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", ""))
        jdbc.execute(javaClass.getResource("/db/migration/V20261201_01__participant_aggregates.sql")!!.readText())
        val store = ParticipantAggregateStore(jdbc)
        val global = UUID.randomUUID()
        val runtime = UUID.randomUUID()
        val result = ParticipantAggregate(UUID.randomUUID(), "https://support/one", "sha256:one")
        repeat(2) { store.record(global, runtime, result) }
        assertEquals(result, store.find(global, runtime))
        assertNull(store.find(global, UUID.randomUUID()))
        assertThrows(IllegalStateException::class.java) { store.record(global, runtime, result.copy(digest = "different")) }
    }
}
