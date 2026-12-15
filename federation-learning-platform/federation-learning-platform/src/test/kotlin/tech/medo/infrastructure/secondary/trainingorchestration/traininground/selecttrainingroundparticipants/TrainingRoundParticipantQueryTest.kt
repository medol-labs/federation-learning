package tech.medo.infrastructure.secondary.trainingorchestration.traininground.selecttrainingroundparticipants

import java.time.LocalDateTime
import tech.medo.trainingorchestration.events.*
import tech.medo.trainingorchestration.trainingjobdashboard.TrainingJobDashboardReadModelProjectionUpdater
import tech.medo.trainingorchestration.trainingroundprogress.TrainingRoundProgressReadModelProjectionUpdater
import tech.medo.trainingorchestration.trainingparticipanteligibility.TrainingParticipantEligibilityReadModelProjectionUpdater
import java.util.UUID
import org.axonframework.messaging.core.MessageType
import org.axonframework.messaging.eventhandling.GenericEventMessage
import tech.medo.federationmanagement.events.ParticipantInvitedEvent
import tech.medo.federationmanagement.events.ParticipantJoinedEvent
import tech.medo.federationmanagement.events.ParticipantSuspendedEvent
import tech.medo.federationmanagement.events.ParticipantRemovedEvent
import tech.medo.federationmanagement.events.ParticipantRejectedEvent
import tech.medo.federationmanagement.events.ParticipantInvitationRevokedEvent
import tech.medo.federationmanagement.federationmembershipdirectory.FederationMembershipDirectoryReadModelProjectionUpdater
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
    @Autowired private val eligibility: TrainingParticipantEligibilityReadModelProjectionUpdater,
    @Autowired private val slots: TrainingRoundSlotLookup,
    @Autowired private val dashboard: TrainingJobDashboardReadModelProjectionUpdater,
    @Autowired private val progress: TrainingRoundProgressReadModelProjectionUpdater,
    @Autowired private val directory: FederationMembershipDirectoryReadModelProjectionUpdater,
    @Autowired private val jdbc: JdbcTemplate,
) {
    private fun message(event: Any) = GenericEventMessage(MessageType(event.javaClass), event)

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
                arrayOf<Any?>(secondRuntime, organization, "Active"),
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
        assertEquals(2L, selection.unmatchedCount)
        assertEquals(1, selection.selectedOrganizationCount)
        assertEquals(2, selection.selectedRuntimeCount)
        assertEquals(
            listOf(TrainingRoundCandidate(organization, runtime, newest), TrainingRoundCandidate(organization, secondRuntime, secondDataset)),
            selection.candidates,
        )

        val submitted = TrainingJobSubmittedEvent(
            UUID.randomUUID(), UUID.randomUUID(), federationId, "Study", null, schemaId, null, null, "train", "train",
        )
        fun ids() = jdbc.queryForList(
            "select eligibility_id from training_participant_eligibility where training_job_id=?",
            UUID::class.java, submitted.trainingJobId,
        ).toSet()
        eligibility.update(submitted, message(submitted))
        val initial = ids()
        assertEquals(4, initial.size)
        eligibility.update(submitted, message(submitted))
        assertEquals(initial, ids())
        assertEquals(setOf(newest, secondDataset), jdbc.queryForList(
            "select dataset_id from training_participant_eligibility where training_job_id=? and eligible=true",
            UUID::class.java, submitted.trainingJobId,
        ).toSet())
        assertEquals(2, jdbc.queryForObject(
            "select count(*) from training_participant_eligibility where training_job_id=? and eligibility_reason is not null",
            Int::class.java, submitted.trainingJobId,
        ))

        val empty = query.select(UUID.randomUUID(), schemaId)
        assertEquals(0L, empty.joinedCount)
        assertEquals(0, empty.selectedRuntimeCount)
        assertTrue(empty.candidates.isEmpty())
    }

    @Test
    fun membershipEventsControlSelectionWithinTheirFederation() {
        val org = UUID.randomUUID()
        val runtime = UUID.randomUUID()
        val schema = UUID.randomUUID()
        val federation = UUID.randomUUID()
        val other = UUID.randomUUID()

        fun checkStatus(id: UUID, status: String) {
            assertEquals(status, jdbc.queryForObject(
                "select membership_status from federation_membership_directory where federation_id=? and organization_id=?",
                String::class.java, id, org,
            ))
        }
        jdbc.update("insert into runtime_identity_catalog (runtime_id,organization_id) values (?,?)", runtime, org)
        jdbc.update("""insert into runtime_dataset_metadata_catalog
            (runtime_dataset_binding_id, organization_id, runtime_id, dataset_id, feature_schema_id, schema_compatible, label_compatible)
            values (?,?,?,?,?,true,true)""", UUID.randomUUID(), org, runtime, UUID.randomUUID(), schema)
        jdbc.update("insert into federation_membership_directory (federation_id,organization_id) values (?,?)", federation, org)
        assertEquals(0L, query.select(federation, schema).joinedCount)
        ParticipantInvitedEvent(federation, "Study", org, "Hospital", "invite").also { directory.update(it, message(it)) }
        checkStatus(federation, "Invited")
        assertEquals(0L, query.select(federation, schema).joinedCount)
        ParticipantJoinedEvent(federation, null, org, null, null).also { directory.update(it, message(it)) }
        checkStatus(federation, "Active")
        assertTrue(query.select(federation, schema).candidates.isEmpty())
        jdbc.update("update runtime_identity_catalog set identity_status='Active' where runtime_id=?", runtime)
        assertEquals(1, query.select(federation, schema).selectedRuntimeCount)
        ParticipantRejectedEvent(other, null, org, null, "no").also { directory.update(it, message(it)) }
        checkStatus(other, "Rejected")
        ParticipantInvitationRevokedEvent(other, null, org, null, "withdrawn").also { directory.update(it, message(it)) }
        checkStatus(other, "InvitationRevoked")
        checkStatus(federation, "Active")
        ParticipantSuspendedEvent(federation, null, org, null, "paused").also { directory.update(it, message(it)) }
        checkStatus(federation, "Suspended")
        assertTrue(query.select(federation, schema).candidates.isEmpty())
        ParticipantRemovedEvent(federation, null, org, null, "removed").also { directory.update(it, message(it)) }
        checkStatus(federation, "Removed")
        assertEquals("Study", jdbc.queryForObject(
            "select federation_name from federation_membership_directory where federation_id=?", String::class.java, federation,
        ))
    }

    @Test
    fun membershipCountersAreScopedAndIdempotent() {
        val fed = UUID.randomUUID()
        val org = UUID.randomUUID()
        jdbc.update("insert into federation_overview (federation_id) values (?)", fed)
        jdbc.update("insert into runtime_identity_catalog (runtime_id,organization_id,identity_status) values (?,?,'Active')", UUID.randomUUID(), org)
        fun count(column: String) = jdbc.queryForObject("select $column from federation_overview where federation_id=?", Int::class.java, fed)
        val invite = ParticipantInvitedEvent(fed, "Test", org, "Hospital", "join")
        repeat(2) { directory.update(invite, message(invite)) }
        assertEquals(1, count("pending_invitation_count"))
        assertEquals(0, count("active_runtime_count"))
        ParticipantJoinedEvent(fed, null, org, null, null).also { directory.update(it, message(it)) }
        assertEquals(0, count("pending_invitation_count"))
        assertEquals(1, count("active_member_count"))
        assertEquals(1, count("active_runtime_count"))
        ParticipantSuspendedEvent(fed, null, org, null, "paused").also { directory.update(it, message(it)) }
        assertEquals(0, count("active_member_count"))
        assertEquals(0, count("active_runtime_count"))
    }

    @Test
    fun jobChangesRefreshFederationAndPreserveDisplayName() {
        val fed = UUID.randomUUID()
        val job = UUID.randomUUID()
        jdbc.update("insert into federation_overview (federation_id, federation_name) values (?, 'Clinic')", fed)
        fun active() = jdbc.queryForObject("select active_training_job_count from federation_overview where federation_id=?", Int::class.java, fed)
        val submitted = TrainingJobSubmittedEvent(job, UUID.randomUUID(), fed, null, null, UUID.randomUUID(), null, null, "train", "train")
        dashboard.update(submitted, message(submitted))
        assertEquals(1, active())
        assertEquals("Clinic", jdbc.queryForObject(
            "select federation_name from training_job_dashboard where training_job_id=?", String::class.java, job,
        ))
        TrainingJobPausedEvent(job, "break").also { dashboard.update(it, message(it)) }
        assertEquals(0, active())
        TrainingJobResumedEvent(job, null).also { dashboard.update(it, message(it)) }
        assertEquals(1, active())
        TrainingJobCanceledEvent(job, null).also { dashboard.update(it, message(it)) }
        assertEquals(0, active())
    }

    @Test
    fun duplicateRejectionIsCountedOnlyOnce() {
        val rejected = ModelUpdateSubmissionRejectedEvent(
            UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
            UUID.randomUUID(), UUID.randomUUID(), java.math.BigDecimal.ONE, "invalid",
        )
        repeat(2) { progress.update(rejected, message(rejected)) }
        assertEquals(1, jdbc.queryForObject(
            "select rejected_update_count from training_round_progress where training_job_id=? and round_id=?",
            Int::class.java, rejected.trainingJobId, rejected.roundId,
        ))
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
