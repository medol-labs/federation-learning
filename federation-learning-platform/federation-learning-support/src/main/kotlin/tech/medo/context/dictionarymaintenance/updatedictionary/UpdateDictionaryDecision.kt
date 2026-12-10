package tech.medo.dictionarymaintenance.updatedictionary

import tech.medo.dictionarymaintenance.updatedictionary.UpdateDictionaryCommand


import tech.medo.dictionarymaintenance.events.DictionaryUpdatedEvent
import tech.medo.dictionarymaintenance.dictionary.DictionaryState


import tech.medo.dictionarymaintenance.domain.states.DictionaryStateEnum


interface UpdateDictionaryDecision {
    fun decide(command: UpdateDictionaryCommand, state: DictionaryState): List<Any> {
        if (state.currentState != DictionaryStateEnum.Registered) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.dictionarymaintenance.updateDictionary.requiresState",
                args = mapOf(
                    "command" to "UpdateDictionary",
                    "aggregate" to "Dictionary",
                    "expectedState" to "Registered",
                    "actualState" to state.currentState.toString()
                ),
                message = "UpdateDictionary requires Dictionary to be Registered."
            )
        }
        return listOf(
            DictionaryUpdatedEvent(dictionaryId = command.dictionaryId, dictionaryName = command.dictionaryName, description = command.description, dictionaryCode = command.dictionaryCode)
        )
    }
}
