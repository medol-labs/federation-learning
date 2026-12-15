package tech.medo.infrastructure.secondary.trainingorchestration.traininground.selecttrainingroundparticipants

import java.time.LocalDateTime
import tech.medo.trainingorchestration.events.*
import tech.medo.trainingorchestration.trainingroundprogress.*
import tech.medo.trainingorchestration.domain.states.TrainingRoundStateEnum
import tech.medo.trainingorchestration.domain.types.TrainingRoundParticipant
import tech.medo.infrastructure.secondary.trainingorchestration.RoundProgressFacts
import tech.medo.infrastructure.secondary.trainingorchestration.RoundProgressFact
import tech.medo.infrastructure.secondary.trainingorchestration.factId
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
    @Autowired private val organizations: tech.medo.organizationmanagement.organizationdirectory.OrganizationDirectoryReadModelProjectionUpdater,
    @Autowired private val eligibility: TrainingParticipantEligibilityReadModelProjectionUpdater,
    @Autowired private val slots: TrainingRoundSlotLookup,
    @Autowired private val dashboard: TrainingJobDashboardReadModelProjectionUpdater,
    @Autowired private val progress: TrainingRoundProgressReadModelProjectionUpdater,
    @Autowired private val directory: FederationMembershipDirectoryReadModelProjectionUpdater,
    @Autowired private val jdbc: JdbcTemplate,
    @Autowired private val rounds: TrainingRoundProgressReadModelRepository,
    @Autowired private val facts: RoundProgressFacts,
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

        assertTrue(query.select(federationId, schemaId).candidates.isEmpty())
        jdbc.update("""insert into runtime_dataset_approval
            (id, organization_id, dataset_id, approval_status, occurred_at, source_sequence)
            select runtime_dataset_binding_id, organization_id, dataset_id, 'Approved', current_timestamp, 1
            from runtime_dataset_metadata_catalog where feature_schema_id=?""", schemaId)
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
            values (?,?,?,?,?,true,true)""", UUID.randomUUID(), org, runtime, org, schema)
        fun report(sequence: Long, status: String) {
            val event = tech.medo.datasetgovernance.events.RuntimeDatasetApprovalRecordedEvent(
                UUID.nameUUIDFromBytes("$org:$sequence".toByteArray()), org, LocalDateTime.of(2026, 1, 1, 12, 0),
                sequence.toString(), org, status,
            )
            organizations.update(event, message(event))
        }
        jdbc.update("insert into organization_directory (organization_id) values (?)", org)
        fun approvedCount() = jdbc.queryForObject(
            "select approved_dataset_count from organization_directory where organization_id=?", Int::class.java, org,
        )
        report(1, "Approved")
        assertEquals(1, approvedCount())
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
        report(2, "ApprovalRevoked")
        report(1, "Approved")
        assertEquals(0, approvedCount())
        assertTrue(query.select(federation, schema).candidates.isEmpty())
        report(3, "Approved")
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
    fun successfulReselectionClearsThePreviousFailure() {
        val job = UUID.randomUUID()
        val round = UUID.randomUUID()
        rounds.save(TrainingRoundProgressReadModelProjection().apply {
            trainingJobId = job
            roundId = round
            state = TrainingRoundStateEnum.Failed
            failedAt = LocalDateTime.now()
            failureReason = "Below quorum"
            blockedReason = failureReason
        })
        val selected = TrainingRoundParticipantsSelectedEvent(
            job, 0, UUID.randomUUID(), null, UUID.randomUUID(), null, UUID.randomUUID(), null, null,
            "binary", round, 1, 2, java.math.BigDecimal.ZERO, "FED_AVG", null, null, null, null, null,
            1, false, listOf(UUID.randomUUID()), listOf(UUID.randomUUID()), emptyList(), 1, 1,
        )
        progress.update(selected, message(selected))
        val row = checkNotNull(rounds.findProjectionById(TrainingRoundProgressReadModelKey(job, round)))
        assertEquals(TrainingRoundStateEnum.ParticipantsSelected, row.state)
        assertEquals(null, row.failureReason)
        assertEquals(null, row.failedAt)
        assertEquals(null, row.blockedReason)
    }

    @Test
    fun lateExecutionReportsDoNotReplaceCompletionOrInflateDashboard() {
        val job = UUID.randomUUID()
        val round = UUID.randomUUID()
        val runtime = UUID.randomUUID()
        val org = UUID.randomUUID()
        val plan = UUID.randomUUID()
        rounds.save(TrainingRoundProgressReadModelProjection().apply {
            trainingJobId = job
            roundId = round
            roundNumber = 1
            minimumNodesPerRound = 1
            selectedRuntimeCount = 1
            state = TrainingRoundStateEnum.Running
            selectedParticipants = listOf(TrainingRoundParticipant(org, runtime, UUID.randomUUID(), null, null, null, null))
        })
        facts.save(RoundProgressFact(factId(round, "plan", plan), round, "Dispatched", runtimeId = runtime))
        jdbc.update("insert into training_job_dashboard (training_job_id, current_round_number) values (?,1)", job)
        val completed = ParticipantExecutionStatusRecordedEvent(
            UUID.randomUUID(), org, LocalDateTime.now(), "3", job, round, 1, runtime, plan,
            UUID.randomUUID(), "attempt-2", "Completed", null,
        )
        val late = completed.copy(reportId = UUID.randomUUID(), sourceSequence = "1",
            runtimeEngineJobId = "attempt-1", executionStatus = "Failed")
        for (event in listOf(completed, late, completed)) {
            progress.update(event, message(event))
            dashboard.update(event, message(event))
        }
        val row = checkNotNull(rounds.findProjectionById(TrainingRoundProgressReadModelKey(job, round)))
        assertEquals(1, row.completedRoundExecutionCount)
        assertEquals(0, row.failedRoundExecutionCount)
        assertEquals(0, row.submittedModelUpdateCount)
        assertEquals(1, jdbc.queryForObject(
            "select started_runtime_count from training_job_dashboard where training_job_id=?", Int::class.java, job,
        ))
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
