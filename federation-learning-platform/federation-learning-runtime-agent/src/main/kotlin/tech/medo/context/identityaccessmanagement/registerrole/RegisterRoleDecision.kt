package tech.medo.identityaccessmanagement.registerrole

import tech.medo.identityaccessmanagement.registerrole.RegisterRoleCommand


import tech.medo.identityaccessmanagement.events.RoleRegisteredEvent
import tech.medo.identityaccessmanagement.events.RoleCodeReservedEvent
import tech.medo.identityaccessmanagement.role.RoleState

import tech.medo.identityaccessmanagement.role.RoleCodeReservationState



interface RegisterRoleDecision {
    fun decide(command: RegisterRoleCommand, roleCodeReservation: RoleCodeReservationState): List<Any> {
        require(!roleCodeReservation.reserved) {
            "Code already exists."
        }
        return listOf(
                        RoleCodeReservedEvent(roleId = command.roleId, roleCode = command.roleCode, normalizedName = command.roleCode.trim().lowercase()),
            RoleRegisteredEvent(roleId = command.roleId, roleCode = command.roleCode, roleName = command.roleName)
        )
    }
}
