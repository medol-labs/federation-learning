package tech.medo.dictionarymaintenance.adddictionaryvalue

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.Test
import tech.medo.dictionarymaintenance.adddictionaryvalue.AddDictionaryValueCommand
import tech.medo.dictionarymaintenance.dictionaryvalue.DictionaryValueDictionaryCodeValueCodeReservationState
import tech.medo.dictionarymaintenance.events.DictionaryValueDictionaryCodeValueCodeReservedEvent
import java.util.UUID
import tech.medo.dictionarymaintenance.domain.types.DictionaryCode
import tech.medo.dictionarymaintenance.domain.types.DictionaryValueCode
import tech.medo.dictionarymaintenance.domain.types.DisplayOrder

class AddDictionaryValueDecisionTest {
    @Test
    fun RejectDuplicateValue() {
        val dictionaryValueDictionaryCodeValueCodeReservation = DictionaryValueDictionaryCodeValueCodeReservationState()
        dictionaryValueDictionaryCodeValueCodeReservation.evolve(
            DictionaryValueDictionaryCodeValueCodeReservedEvent(
                dictionaryValueId = java.util.UUID.randomUUID(),
                dictionaryCode = DictionaryCode("EXAMPLE"),
                valueCode = DictionaryValueCode("ONE"),
                normalizedDictionaryCode = DictionaryCode("EXAMPLE").value.trim().lowercase(),
                normalizedValueCode = DictionaryValueCode("ONE").value.trim().lowercase()
            )
        )

        assertThrows<IllegalArgumentException> {
            (object : AddDictionaryValueDecision {}).decide(
                        AddDictionaryValueCommand(
                        dictionaryValueId = java.util.UUID.randomUUID(),
                        dictionaryId = java.util.UUID.randomUUID(),
                        dictionaryCode = DictionaryCode("EXAMPLE"),
                        valueCode = DictionaryValueCode("ONE"),
                        defaultDisplayName = "",
                        displayOrder = null,
                        description = null,
                        active = true
                        ),
                            dictionaryValueDictionaryCodeValueCodeReservation = dictionaryValueDictionaryCodeValueCodeReservation
                    )
        }
    }

    @Test
    fun RejectInitiallyDisabledValue() {
        val dictionaryValueDictionaryCodeValueCodeReservation = DictionaryValueDictionaryCodeValueCodeReservationState()

        assertThrows<IllegalArgumentException> {
            (object : AddDictionaryValueDecision {}).decide(
                        AddDictionaryValueCommand(
                        dictionaryValueId = java.util.UUID.randomUUID(),
                        dictionaryId = java.util.UUID.randomUUID(),
                        dictionaryCode = DictionaryCode("EXAMPLE"),
                        valueCode = DictionaryValueCode("ONE"),
                        defaultDisplayName = "",
                        displayOrder = null,
                        description = null,
                        active = false
                        ),
                            dictionaryValueDictionaryCodeValueCodeReservation = dictionaryValueDictionaryCodeValueCodeReservation
                    )
        }
    }
}
