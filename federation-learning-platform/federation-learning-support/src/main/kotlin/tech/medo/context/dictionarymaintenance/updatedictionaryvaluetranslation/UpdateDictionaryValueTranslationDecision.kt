package tech.medo.dictionarymaintenance.updatedictionaryvaluetranslation

import tech.medo.dictionarymaintenance.updatedictionaryvaluetranslation.UpdateDictionaryValueTranslationCommand


import tech.medo.dictionarymaintenance.events.DictionaryValueTranslationUpdatedEvent
import tech.medo.dictionarymaintenance.dictionaryvaluetranslation.DictionaryValueTranslationState


import tech.medo.dictionarymaintenance.domain.states.DictionaryValueTranslationStateEnum


interface UpdateDictionaryValueTranslationDecision {
    fun decide(command: UpdateDictionaryValueTranslationCommand, state: DictionaryValueTranslationState): List<Any> {
        if (state.currentState != DictionaryValueTranslationStateEnum.Active) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.dictionarymaintenance.updateDictionaryValueTranslation.requiresState",
                args = mapOf(
                    "command" to "UpdateDictionaryValueTranslation",
                    "aggregate" to "DictionaryValueTranslation",
                    "expectedState" to "Active",
                    "actualState" to state.currentState.toString()
                ),
                message = "UpdateDictionaryValueTranslation requires DictionaryValueTranslation to be Active."
            )
        }
        return listOf(
            DictionaryValueTranslationUpdatedEvent(dictionaryValueTranslationId = command.dictionaryValueTranslationId, dictionaryValueId = command.dictionaryValueId, dictionaryCode = command.dictionaryCode, valueCode = command.valueCode, locale = command.locale, displayName = command.displayName, description = command.description)
        )
    }
}
