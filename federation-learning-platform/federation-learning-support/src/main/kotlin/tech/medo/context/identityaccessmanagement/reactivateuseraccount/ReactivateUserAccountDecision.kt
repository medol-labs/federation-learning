package tech.medo.identityaccessmanagement.reactivateuseraccount

import tech.medo.identityaccessmanagement.reactivateuseraccount.ReactivateUserAccountCommand


import tech.medo.identityaccessmanagement.events.UserAccountReactivatedEvent
import tech.medo.identityaccessmanagement.useraccount.UserAccountState


import tech.medo.identityaccessmanagement.domain.states.UserAccountStateEnum


interface ReactivateUserAccountDecision {
    fun decide(command: ReactivateUserAccountCommand, state: UserAccountState): List<Any> {
        if (state.currentState != UserAccountStateEnum.Deactivated) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.identityaccessmanagement.reactivateUserAccount.requiresState",
                args = mapOf(
                    "command" to "ReactivateUserAccount",
                    "aggregate" to "UserAccount",
                    "expectedState" to "Deactivated",
                    "actualState" to state.currentState.toString()
                ),
                message = "ReactivateUserAccount requires UserAccount to be Deactivated."
            )
        }
        return listOf(
            UserAccountReactivatedEvent(userAccountId = command.userAccountId, reason = command.reason)
        )
    }
}
