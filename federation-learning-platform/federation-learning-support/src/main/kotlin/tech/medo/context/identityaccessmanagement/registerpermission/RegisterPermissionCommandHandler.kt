package tech.medo.identityaccessmanagement.registerpermission

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.identityaccessmanagement.registerpermission.RegisterPermissionCommand





import tech.medo.identityaccessmanagement.permission.PermissionCodeReservationState

@Component
class RegisterPermissionCommandHandler(
    private val decision: RegisterPermissionDecision
) {
    @CommandHandler
    fun handle(
        command: RegisterPermissionCommand,
        @InjectEntity(idProperty = "permissionCodeSelection") permissionCodeReservation: PermissionCodeReservationState,
        eventAppender: EventAppender
    ) {

        eventAppender.append(decision.decide(command, permissionCodeReservation))

    }
}
