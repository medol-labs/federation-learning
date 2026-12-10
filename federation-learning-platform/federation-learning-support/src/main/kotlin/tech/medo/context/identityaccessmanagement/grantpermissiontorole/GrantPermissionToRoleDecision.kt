package tech.medo.identityaccessmanagement.grantpermissiontorole

import tech.medo.identityaccessmanagement.grantpermissiontorole.GrantPermissionToRoleCommand


import tech.medo.identityaccessmanagement.events.PermissionGrantedToRoleEvent
import tech.medo.identityaccessmanagement.events.PermissionRevokedFromRoleEvent
import tech.medo.identityaccessmanagement.role.RoleState


import tech.medo.identityaccessmanagement.domain.states.RoleStateEnum


interface GrantPermissionToRoleDecision {
    fun decide(command: GrantPermissionToRoleCommand, state: RoleState): List<Any> {
        if (state.currentState != RoleStateEnum.Registered) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.identityaccessmanagement.grantPermissionToRole.requiresState",
                args = mapOf(
                    "command" to "GrantPermissionToRole",
                    "aggregate" to "Role",
                    "expectedState" to "Registered",
                    "actualState" to state.currentState.toString()
                ),
                message = "GrantPermissionToRole requires Role to be Registered."
            )
        }
        return command.permissionCodes.map { permissionCode ->
                PermissionGrantedToRoleEvent(roleId = command.roleId, roleCode = command.roleCode, permissionCode = permissionCode)
            }
    }
}
