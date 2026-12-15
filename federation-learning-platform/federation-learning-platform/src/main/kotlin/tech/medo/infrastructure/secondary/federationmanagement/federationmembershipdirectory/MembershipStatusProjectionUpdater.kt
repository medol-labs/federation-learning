package tech.medo.infrastructure.secondary.federationmanagement.federationmembershipdirectory

import java.util.UUID
import tech.medo.infrastructure.secondary.federationmanagement.FederationCounts
import org.axonframework.messaging.eventhandling.EventMessage
import org.springframework.context.annotation.Primary
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.federationmanagement.domain.states.FederationMembershipStateEnum
import tech.medo.federationmanagement.events.ParticipantInvitationRevokedEvent
import tech.medo.federationmanagement.events.ParticipantInvitedEvent
import tech.medo.federationmanagement.events.ParticipantJoinedEvent
import tech.medo.federationmanagement.events.ParticipantRejectedEvent
import tech.medo.federationmanagement.events.ParticipantRemovedEvent
import tech.medo.federationmanagement.events.ParticipantSuspendedEvent
import tech.medo.federationmanagement.federationmembershipdirectory.DefaultFederationMembershipDirectoryReadModelProjectionUpdater
import tech.medo.federationmanagement.federationmembershipdirectory.FederationMembershipDirectoryReadModelKey
import tech.medo.federationmanagement.federationmembershipdirectory.FederationMembershipDirectoryReadModelProjection
import tech.medo.federationmanagement.federationmembershipdirectory.FederationMembershipDirectoryReadModelRepository
import tech.medo.shared.application.metadata.ProjectionMetadata

@Component
@Primary
@Transactional
class MembershipStatusProjectionUpdater(
    private val counts: FederationCounts,
    private val directory: FederationMembershipDirectoryReadModelRepository,
) : DefaultFederationMembershipDirectoryReadModelProjectionUpdater(directory) {
    override fun update(event: ParticipantInvitedEvent, message: EventMessage) =
        record(event.federationId, event.organizationId, FederationMembershipStateEnum.Invited, message) {
            event.federationName?.let { federationName = it }
            event.organizationName?.let { organizationName = it }
            invitationNote = event.invitationNote
        }

    override fun update(event: ParticipantJoinedEvent, message: EventMessage) =
        record(event.federationId, event.organizationId, FederationMembershipStateEnum.Active, message) {
            event.approvalNote?.let { approvalNote = it }
        }

    override fun update(event: ParticipantRejectedEvent, message: EventMessage) =
        record(event.federationId, event.organizationId, FederationMembershipStateEnum.Rejected, message)

    override fun update(event: ParticipantInvitationRevokedEvent, message: EventMessage) =
        record(event.federationId, event.organizationId, FederationMembershipStateEnum.InvitationRevoked, message)

    override fun update(event: ParticipantSuspendedEvent, message: EventMessage) =
        record(event.federationId, event.organizationId, FederationMembershipStateEnum.Suspended, message)

    override fun update(event: ParticipantRemovedEvent, message: EventMessage) =
        record(event.federationId, event.organizationId, FederationMembershipStateEnum.Removed, message)

    private fun record(
        federationId: UUID,
        organizationId: UUID,
        status: FederationMembershipStateEnum,
        message: EventMessage,
        enrich: FederationMembershipDirectoryReadModelProjection.() -> Unit = {},
    ) {
        val key = FederationMembershipDirectoryReadModelKey(federationId = federationId, organizationId = organizationId)
        val row = directory.findProjectionById(key) ?: FederationMembershipDirectoryReadModelProjection()
        row.federationId = federationId
        row.organizationId = organizationId
        row.membershipStatus = status.name
        row.enrich()
        ProjectionMetadata.assign(row, message)
        directory.save(row)
        counts.refresh(federationId)
    }
}
