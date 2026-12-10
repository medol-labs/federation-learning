package tech.medo.identityaccessmanagement.permission

import org.axonframework.eventsourcing.annotation.EventCriteriaBuilder
import org.axonframework.eventsourcing.annotation.EventSourcingHandler
import org.axonframework.eventsourcing.annotation.reflection.EntityCreator
import org.axonframework.extension.spring.stereotype.EventSourced
import org.axonframework.messaging.eventstreaming.EventCriteria
import org.axonframework.messaging.eventstreaming.Tag
import tech.medo.identityaccessmanagement.events.PermissionCodeReservedEvent
import java.util.UUID;


@EventSourced(idType = PermissionCodeSelection::class)
class PermissionCodeReservationState @EntityCreator constructor() {

    var reserved: Boolean = false
    var permissionId: UUID? = null

    companion object {
        @JvmStatic
        @EventCriteriaBuilder
        fun resolveCriteria(selection: PermissionCodeSelection): EventCriteria = EventCriteria.havingTags(
                Tag.of(PermissionCodeReservationTags.PERMISSION_CODE, selection.normalizedName)
        )
    }

    @EventSourcingHandler
    fun evolve(event: PermissionCodeReservedEvent): PermissionCodeReservationState = apply {
        reserved = true
        permissionId = event.permissionId
    }
}
