package tech.medo.infrastructure.secondary.trainingorchestration.traininground.selecttrainingroundparticipants

import java.time.LocalDateTime
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import tech.medo.infrastructure.secondary.trainingorchestration.traininground.starttraininground.TrainingRoundSlotLookup

@SpringBootTest(properties = [
    "spring.docker.compose.enabled=false",
    "spring.flyway.enabled=false",
    // H2 can reuse captured CTE parameters from the cached query plan across JDBC executions.
    "spring.datasource.url=jdbc:h2:mem:round-participant-query;DB_CLOSE_DELAY=-1;QUERY_CACHE_SIZE=0",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "axon.axonserver.enabled=false",
    "axon.axonserver.event-store.enabled=false",
    "axon.update-check.disabled=true",
    "medol.axon.event-storage=inmemory",
])
class TrainingRoundParticipantQueryTest(
    @Autowired private val query: TrainingRoundParticipantQuery,
    @Autowired private val slots: TrainingRoundSlotLookup,
    @Autowired private val jdbc: JdbcTemplate,
) {
    @Test
    fun databaseSelectsLatestCompatibleBindingAndCountsDistinctParticipants() {
        val federationId = UUID.randomUUID()
        val schemaId = UUID.randomUUID()
        val organization = UUID.randomUUID()
        val otherOrganization = UUID.randomUUID()
        val excluded = UUID.randomUUID()
        val runtime = UUID.randomUUID()
        val secondRuntime = UUID.randomUUID()
        val offlineRuntime = UUID.randomUUID()
        val newest = UUID.randomUUID()
        val secondDataset = UUID.randomUUID()
        val now = LocalDateTime.of(2026, 1, 1, 12, 0)

        jdbc.batchUpdate(
            "insert into federation_membership_directory (federation_id, organization_id, membership_status) values (?, ?, ?)",
            listOf(
                arrayOf<Any?>(federationId, organization, "Joined"),
                arrayOf<Any?>(federationId, otherOrganization, "APPROVED"),
                arrayOf<Any?>(federationId, excluded, "Rejected"),
            ),
        )
        jdbc.batchUpdate(
            "insert into runtime_identity_catalog (runtime_id, organization_id, identity_status) values (?, ?, ?)",
            listOf(
                arrayOf<Any?>(runtime, organization, "Active"),
                arrayOf<Any?>(secondRuntime, organization, null),
                arrayOf<Any?>(offlineRuntime, otherOrganization, "Revoked"),
            ),
        )
        val metadata = (1..25).map {
            arrayOf<Any?>(UUID.randomUUID(), organization, runtime, UUID.randomUUID(), schemaId, true, true, now.minusDays(it.toLong()))
        } + listOf(
            arrayOf<Any?>(UUID.randomUUID(), organization, runtime, newest, schemaId, true, true, now),
            arrayOf<Any?>(UUID.randomUUID(), organization, secondRuntime, secondDataset, schemaId, true, true, now.minusHours(1)),
            arrayOf<Any?>(UUID.randomUUID(), otherOrganization, offlineRuntime, UUID.randomUUID(), schemaId, true, true, now),
            arrayOf<Any?>(UUID.randomUUID(), otherOrganization, runtime, UUID.randomUUID(), schemaId, true, true, now.plusHours(1)),
            arrayOf<Any?>(UUID.randomUUID(), organization, runtime, UUID.randomUUID(), schemaId, true, false, now.plusHours(2)),
            arrayOf<Any?>(UUID.randomUUID(), excluded, runtime, UUID.randomUUID(), schemaId, true, true, now.plusHours(3)),
        )
        jdbc.batchUpdate(
            """insert into runtime_dataset_metadata_catalog
                (runtime_dataset_binding_id, organization_id, runtime_id, dataset_id, feature_schema_id,
                 schema_compatible, label_compatible, profiled_at)
                values (?, ?, ?, ?, ?, ?, ?, ?)""",
            metadata,
        )

        val selection = query.select(federationId, schemaId)
        assertEquals(2L, selection.joinedCount)
        assertEquals(29L, selection.compatibleCount)
        assertEquals(2L, selection.activeCount)
        assertEquals(1L, selection.unmatchedCount)
        assertEquals(1, selection.selectedOrganizationCount)
        assertEquals(2, selection.selectedRuntimeCount)
        assertEquals(
            listOf(TrainingRoundCandidate(organization, runtime, newest), TrainingRoundCandidate(organization, secondRuntime, secondDataset)),
            selection.candidates,
        )

        val empty = query.select(UUID.randomUUID(), schemaId)
        assertEquals(0L, empty.joinedCount)
        assertEquals(0, empty.selectedRuntimeCount)
        assertTrue(empty.candidates.isEmpty())
    }

    @Test
    fun checksStartedSlotsWithoutLoadingRoundRows() {
        val job = UUID.randomUUID()
        jdbc.update(
            "insert into training_round_progress (training_job_id, round_id, round_number, state) values (?, ?, ?, ?)",
            job, UUID.randomUUID(), 2, "Running",
        )
        assertTrue(slots.hasStarted(job, 2))
        assertFalse(slots.hasStarted(job, 1))
        assertFalse(slots.hasStarted(UUID.randomUUID(), 2))
    }
}
