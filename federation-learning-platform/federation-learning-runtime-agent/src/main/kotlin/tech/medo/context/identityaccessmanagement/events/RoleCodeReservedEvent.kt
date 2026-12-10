package tech.medo.identityaccessmanagement.events

import org.axonframework.eventsourcing.annotation.EventTag
import org.axonframework.messaging.eventhandling.annotation.Event
import java.util.UUID;


@Event
data class RoleCodeReservedEvent(
    val roleId: UUID,
    val roleCode: String,
    @EventTag(key = "roleCode")
    val normalizedName: String
)
