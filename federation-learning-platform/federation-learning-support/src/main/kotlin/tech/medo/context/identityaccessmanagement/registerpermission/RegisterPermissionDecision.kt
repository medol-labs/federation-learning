package tech.medo.identityaccessmanagement.registerpermission

import tech.medo.identityaccessmanagement.registerpermission.RegisterPermissionCommand


import tech.medo.identityaccessmanagement.events.PermissionRegisteredEvent
import tech.medo.identityaccessmanagement.events.PermissionCodeReservedEvent
import tech.medo.identityaccessmanagement.permission.PermissionState

import tech.medo.identityaccessmanagement.permission.PermissionCodeReservationState



interface RegisterPermissionDecision {
    fun decide(command: RegisterPermissionCommand, permissionCodeReservation: PermissionCodeReservationState): List<Any> {
        require(!permissionCodeReservation.reserved) {
            "Code already exists."
        }
        return listOf(
                        PermissionCodeReservedEvent(permissionId = command.permissionId, permissionCode = command.permissionCode, normalizedName = command.permissionCode.trim().lowercase()),
            PermissionRegisteredEvent(permissionId = command.permissionId, permissionCode = command.permissionCode, permissionName = command.permissionName, description = command.description)
        )
    }
}
