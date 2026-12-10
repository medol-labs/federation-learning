package tech.medo.identityaccessmanagement.generateuseraccountloginpassword

import tech.medo.identityaccessmanagement.generateuseraccountloginpassword.GenerateUserAccountLoginPasswordCommand

import tech.medo.identityaccessmanagement.generateuseraccountloginpassword.GenerateUserAccountLoginPasswordResult
import tech.medo.identityaccessmanagement.events.UserAccountLoginPasswordGeneratedEvent
import tech.medo.identityaccessmanagement.useraccount.UserAccountState


import tech.medo.identityaccessmanagement.domain.states.UserAccountStateEnum


interface GenerateUserAccountLoginPasswordDecision {
    fun decide(command: GenerateUserAccountLoginPasswordCommand, state: UserAccountState, portResult: GenerateUserAccountLoginPasswordResult): List<Any> {
        if (state.currentState != UserAccountStateEnum.Active) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.identityaccessmanagement.generateUserAccountLoginPassword.requiresState",
                args = mapOf(
                    "command" to "GenerateUserAccountLoginPassword",
                    "aggregate" to "UserAccount",
                    "expectedState" to "Active",
                    "actualState" to state.currentState.toString()
                ),
                message = "GenerateUserAccountLoginPassword requires UserAccount to be Active."
            )
        }
        return when (portResult) {
                    is GenerateUserAccountLoginPasswordResult.Succeeded -> listOf(
            UserAccountLoginPasswordGeneratedEvent(userAccountId = command.userAccountId, passwordHash = portResult.passwordHash, passwordResetRequired = command.passwordResetRequired)
            )
                }
    }
}
