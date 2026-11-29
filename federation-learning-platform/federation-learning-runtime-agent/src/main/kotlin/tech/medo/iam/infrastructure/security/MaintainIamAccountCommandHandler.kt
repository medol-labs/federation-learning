package tech.medo.iam.infrastructure.security

import java.util.UUID
import org.axonframework.messaging.commandhandling.annotation.Command
import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.axonframework.modelling.annotation.TargetEntityId
import org.springframework.stereotype.Component
import tech.medo.identityaccessmanagement.domain.states.UserAccountStateEnum
import tech.medo.identityaccessmanagement.events.UserAccountPasswordChangedEvent
import tech.medo.identityaccessmanagement.events.UserAccountProfileUpdatedEvent
import tech.medo.identityaccessmanagement.useraccount.UserAccountSelection
import tech.medo.identityaccessmanagement.useraccount.UserAccountState
import tech.medo.shared.domain.CommandRejectedException

@Command
data class UpdateOwnIamProfileCommand(
    val userAccountId: UUID,
    val displayName: String?,
    val contactEmail: String?,
) {
    @TargetEntityId
    val selection = UserAccountSelection(userAccountId = userAccountId)
}

@Command
class ChangeOwnIamPasswordCommand(
    val userAccountId: UUID,
    val expectedPasswordHash: String,
    val passwordHash: String,
) {
    @TargetEntityId
    val selection = UserAccountSelection(userAccountId = userAccountId)
}

@Component
class MaintainIamAccountCommandHandler {
    @CommandHandler
    fun update(
        command: UpdateOwnIamProfileCommand,
        @InjectEntity(idProperty = "userAccountId") state: UserAccountState,
        events: EventAppender,
    ) {
        requireActive(state)
        events.append(listOf(UserAccountProfileUpdatedEvent(command.userAccountId, command.displayName, command.contactEmail)))
    }

    @CommandHandler
    fun changePassword(
        command: ChangeOwnIamPasswordCommand,
        @InjectEntity(idProperty = "userAccountId") state: UserAccountState,
        events: EventAppender,
    ) {
        requireActive(state)
        if (state.passwordHash != command.expectedPasswordHash) {
            throw CommandRejectedException(
                "IAM_PASSWORD_CHANGED", "account.profile.passwordRejected",
                message = "The current password has changed. Try again.",
            )
        }
        events.append(listOf(UserAccountPasswordChangedEvent(command.userAccountId, command.passwordHash, false)))
    }

    private fun requireActive(state: UserAccountState) {
        if (state.currentState != UserAccountStateEnum.Active) {
            throw CommandRejectedException(
                "IAM_ACCOUNT_INACTIVE", "account.profile.loadError", message = "The account is not active.",
            )
        }
    }
}
