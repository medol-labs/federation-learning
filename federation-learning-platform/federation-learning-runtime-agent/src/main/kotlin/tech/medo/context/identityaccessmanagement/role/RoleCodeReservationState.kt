package tech.medo.identityaccessmanagement.role

import org.axonframework.eventsourcing.annotation.EventCriteriaBuilder
import org.axonframework.eventsourcing.annotation.EventSourcingHandler
import org.axonframework.eventsourcing.annotation.reflection.EntityCreator
import org.axonframework.extension.spring.stereotype.EventSourced
import org.axonframework.messaging.eventstreaming.EventCriteria
import org.axonframework.messaging.eventstreaming.Tag
import tech.medo.identityaccessmanagement.events.RoleCodeReservedEvent
import java.util.UUID;


@EventSourced(idType = RoleCodeSelection::class)
class RoleCodeReservationState @EntityCreator constructor() {

    var reserved: Boolean = false
    var roleId: UUID? = null

    companion object {
        @JvmStatic
        @EventCriteriaBuilder
        fun resolveCriteria(selection: RoleCodeSelection): EventCriteria = EventCriteria.havingTags(
                Tag.of(RoleCodeReservationTags.ROLE_CODE, selection.normalizedName)
        )
    }

    @EventSourcingHandler
    fun evolve(event: RoleCodeReservedEvent): RoleCodeReservationState = apply {
        reserved = true
        roleId = event.roleId
    }
}
