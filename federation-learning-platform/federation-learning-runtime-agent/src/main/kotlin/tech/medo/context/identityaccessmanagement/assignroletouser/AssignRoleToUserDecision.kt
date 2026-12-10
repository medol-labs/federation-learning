package tech.medo.identityaccessmanagement.assignroletouser

import tech.medo.identityaccessmanagement.assignroletouser.AssignRoleToUserCommand


import tech.medo.identityaccessmanagement.events.RoleAssignedToUserEvent
import tech.medo.identityaccessmanagement.events.RoleUnassignedFromUserEvent
import tech.medo.identityaccessmanagement.useraccount.UserAccountState


import tech.medo.identityaccessmanagement.domain.states.UserAccountStateEnum


interface AssignRoleToUserDecision {
    fun decide(command: AssignRoleToUserCommand, state: UserAccountState): List<Any> {
        if (state.currentState != UserAccountStateEnum.Active) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.identityaccessmanagement.assignRoleToUser.requiresState",
                args = mapOf(
                    "command" to "AssignRoleToUser",
                    "aggregate" to "UserAccount",
                    "expectedState" to "Active",
                    "actualState" to state.currentState.toString()
                ),
                message = "AssignRoleToUser requires UserAccount to be Active."
            )
        }
        return command.roleCodes.map { roleCode ->
                RoleAssignedToUserEvent(userAccountId = command.userAccountId, roleCode = roleCode)
            }
    }
}
