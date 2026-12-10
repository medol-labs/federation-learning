package tech.medo.identityaccessmanagement.registerpermission

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.Test
import tech.medo.identityaccessmanagement.registerpermission.RegisterPermissionCommand
import tech.medo.identityaccessmanagement.permission.PermissionCodeReservationState
import tech.medo.identityaccessmanagement.events.PermissionCodeReservedEvent
import java.util.UUID

class RegisterPermissionDecisionTest {
    @Test
    fun RejectDuplicatePermissionCode() {
        val permissionCodeReservation = PermissionCodeReservationState()
        permissionCodeReservation.evolve(
            PermissionCodeReservedEvent(
                permissionId = java.util.UUID.randomUUID(),
                permissionCode = "example",
                normalizedName = "example".trim().lowercase()
            )
        )

        assertThrows<IllegalArgumentException> {
            (object : RegisterPermissionDecision {}).decide(
                        RegisterPermissionCommand(
                        permissionId = java.util.UUID.randomUUID(),
                        permissionCode = "example",
                        permissionName = "",
                        description = null
                        ),
                            permissionCodeReservation = permissionCodeReservation
                    )
        }
    }
}
