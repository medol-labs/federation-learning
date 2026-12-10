package tech.medo.identityaccessmanagement.deactivateuseraccount

import tech.medo.identityaccessmanagement.deactivateuseraccount.DeactivateUserAccountCommand


import tech.medo.identityaccessmanagement.events.UserAccountDeactivatedEvent
import tech.medo.identityaccessmanagement.useraccount.UserAccountState


import tech.medo.identityaccessmanagement.domain.states.UserAccountStateEnum


interface DeactivateUserAccountDecision {
    fun decide(command: DeactivateUserAccountCommand, state: UserAccountState): List<Any> {
        if (state.currentState != UserAccountStateEnum.Active) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.identityaccessmanagement.deactivateUserAccount.requiresState",
                args = mapOf(
                    "command" to "DeactivateUserAccount",
                    "aggregate" to "UserAccount",
                    "expectedState" to "Active",
                    "actualState" to state.currentState.toString()
                ),
                message = "DeactivateUserAccount requires UserAccount to be Active."
            )
        }
        return listOf(
            UserAccountDeactivatedEvent(userAccountId = command.userAccountId, reason = command.reason)
        )
    }
}
