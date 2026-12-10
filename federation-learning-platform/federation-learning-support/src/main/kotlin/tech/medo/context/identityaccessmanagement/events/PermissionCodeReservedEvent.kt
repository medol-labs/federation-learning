package tech.medo.identityaccessmanagement.events

import org.axonframework.eventsourcing.annotation.EventTag
import org.axonframework.messaging.eventhandling.annotation.Event
import java.util.UUID;


@Event
data class PermissionCodeReservedEvent(
    val permissionId: UUID,
    val permissionCode: String,
    @EventTag(key = "permissionCode")
    val normalizedName: String
)
