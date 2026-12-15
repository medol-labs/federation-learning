package tech.medo.infrastructure.secondary.federationmanagement

import jakarta.persistence.EntityManager
import java.util.UUID
import org.axonframework.messaging.eventhandling.EventMessage
import org.springframework.context.annotation.Primary
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.federationmanagement.events.*
import tech.medo.federationmanagement.federationoverview.*

@Component
class FederationCounts(private val jdbc: JdbcTemplate, private val entities: EntityManager) {
    fun refreshOrganization(organizationId: UUID) {
        entities.flush()
        jdbc.queryForList(
            "select federation_id from federation_membership_directory where organization_id = ? order by federation_id",
            UUID::class.java, organizationId,
        ).forEach(::refresh)
    }

    // Lock before counting: separate Axon processors can update the same federation concurrently.
    fun refresh(federationId: UUID) {
        entities.flush()
        if (jdbc.queryForList("select federation_id from federation_overview where federation_id = ? for update",
                UUID::class.java, federationId).isEmpty()) return
        jdbc.update(
            """
            update federation_overview set
                active_member_count = (select count(*) from federation_membership_directory
                    where federation_id = ? and lower(membership_status) in ('active','joined','approved')),
                pending_invitation_count = (select count(*) from federation_membership_directory
                    where federation_id = ? and lower(membership_status) = 'invited'),
                active_runtime_count = (select count(distinct r.runtime_id) from runtime_identity_catalog r
                    join federation_membership_directory m on m.organization_id = r.organization_id
                    where m.federation_id = ? and lower(m.membership_status) in ('active','joined','approved')
                      and lower(r.identity_status) = 'active'),
                active_training_job_count = (select count(*) from training_job_dashboard
                    where federation_id = ? and state in ('Submitted','Running'))
            where federation_id = ?
            """.trimIndent(),
            federationId, federationId, federationId, federationId, federationId,
        )
    }
}

@Component
@Primary
@Transactional
class FederationOverviewUpdater(
    rows: FederationOverviewReadModelRepository,
    private val counts: FederationCounts,
) : DefaultFederationOverviewReadModelProjectionUpdater(rows) {
    override fun update(event: FederationCreatedEvent, message: EventMessage) {
        super.update(event, message)
        counts.refresh(event.federationId)
    }

    override fun update(event: FederationActivatedEvent, message: EventMessage) {
        super.update(event, message)
        counts.refresh(event.federationId)
    }

    override fun update(event: FederationSuspendedEvent, message: EventMessage) {
        super.update(event, message)
        counts.refresh(event.federationId)
    }

    override fun update(event: FederationReactivatedEvent, message: EventMessage) {
        super.update(event, message)
        counts.refresh(event.federationId)
    }

    // The membership and job updaters refresh counts after their own writes.
    override fun update(event: ParticipantInvitedEvent, message: EventMessage) = counts.refresh(event.federationId)
    override fun update(event: ParticipantJoinedEvent, message: EventMessage) = counts.refresh(event.federationId)
    override fun update(event: ParticipantRejectedEvent, message: EventMessage) = counts.refresh(event.federationId)
    override fun update(event: ParticipantInvitationRevokedEvent, message: EventMessage) = counts.refresh(event.federationId)
    override fun update(event: ParticipantRemovedEvent, message: EventMessage) = counts.refresh(event.federationId)
    override fun update(event: ParticipantSuspendedEvent, message: EventMessage) = counts.refresh(event.federationId)
    override fun update(event: tech.medo.trainingorchestration.events.TrainingJobSubmittedEvent, message: EventMessage) = counts.refresh(event.federationId)
}
