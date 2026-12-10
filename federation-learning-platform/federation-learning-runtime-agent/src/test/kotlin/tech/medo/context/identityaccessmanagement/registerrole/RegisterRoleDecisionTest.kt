package tech.medo.identityaccessmanagement.registerrole

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.Test
import tech.medo.identityaccessmanagement.registerrole.RegisterRoleCommand
import tech.medo.identityaccessmanagement.role.RoleCodeReservationState
import tech.medo.identityaccessmanagement.events.RoleCodeReservedEvent
import java.util.UUID

class RegisterRoleDecisionTest {
    @Test
    fun RejectDuplicateRoleCode() {
        val roleCodeReservation = RoleCodeReservationState()
        roleCodeReservation.evolve(
            RoleCodeReservedEvent(
                roleId = java.util.UUID.randomUUID(),
                roleCode = "example",
                normalizedName = "example".trim().lowercase()
            )
        )

        assertThrows<IllegalArgumentException> {
            (object : RegisterRoleDecision {}).decide(
                        RegisterRoleCommand(
                        roleId = java.util.UUID.randomUUID(),
                        roleCode = "example",
                        roleName = ""
                        ),
                            roleCodeReservation = roleCodeReservation
                    )
        }
    }
}
