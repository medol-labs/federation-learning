package tech.medo.dictionarymaintenance.adddictionaryvalue

import tech.medo.dictionarymaintenance.adddictionaryvalue.AddDictionaryValueCommand


import tech.medo.dictionarymaintenance.events.DictionaryValueAddedEvent
import tech.medo.dictionarymaintenance.events.DictionaryValueDictionaryCodeValueCodeReservedEvent
import tech.medo.dictionarymaintenance.dictionaryvalue.DictionaryValueState

import tech.medo.dictionarymaintenance.dictionaryvalue.DictionaryValueDictionaryCodeValueCodeReservationState



interface AddDictionaryValueDecision {
    fun decide(command: AddDictionaryValueCommand, dictionaryValueDictionaryCodeValueCodeReservation: DictionaryValueDictionaryCodeValueCodeReservationState): List<Any> {
        if (!(command.active == true)) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_ASSERTION_FAILED",
                i18nKey = "errors.commandAssertionFailed",
                args = mapOf("command" to "AddDictionaryValue", "expression" to "assert AddDictionaryValue.active == true"),
                message = "Command validation failed."
            )
        }
        require(!dictionaryValueDictionaryCodeValueCodeReservation.reserved) {
            "DictionaryCode ValueCode already exists."
        }
        return listOf(
                        DictionaryValueDictionaryCodeValueCodeReservedEvent(dictionaryValueId = command.dictionaryValueId, dictionaryCode = command.dictionaryCode, valueCode = command.valueCode, normalizedDictionaryCode = command.dictionaryCode.value.trim().lowercase(), normalizedValueCode = command.valueCode.value.trim().lowercase()),
            DictionaryValueAddedEvent(dictionaryValueId = command.dictionaryValueId, dictionaryId = command.dictionaryId, dictionaryCode = command.dictionaryCode, valueCode = command.valueCode, defaultDisplayName = command.defaultDisplayName, displayOrder = command.displayOrder, description = command.description, active = command.active)
        )
    }
}
