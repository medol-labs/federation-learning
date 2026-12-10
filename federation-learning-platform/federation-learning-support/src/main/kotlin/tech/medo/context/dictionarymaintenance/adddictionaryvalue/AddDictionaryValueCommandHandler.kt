package tech.medo.dictionarymaintenance.adddictionaryvalue

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.dictionarymaintenance.adddictionaryvalue.AddDictionaryValueCommand

import tech.medo.dictionarymaintenance.dictionarycatalog.DictionaryCatalogReadModelRepository
import tech.medo.dictionarymaintenance.domain.states.DictionaryStateEnum


import tech.medo.dictionarymaintenance.dictionaryvalue.DictionaryValueDictionaryCodeValueCodeReservationState

@Component
class AddDictionaryValueCommandHandler(
    private val decision: AddDictionaryValueDecision,
    private val dictionaryCatalogReadModelRepository: DictionaryCatalogReadModelRepository
) {
    @CommandHandler
    fun handle(
        command: AddDictionaryValueCommand,
        @InjectEntity(idProperty = "dictionaryValueDictionaryCodeValueCodeSelection") dictionaryValueDictionaryCodeValueCodeReservation: DictionaryValueDictionaryCodeValueCodeReservationState,
        eventAppender: EventAppender
    ) {

        val dictionaryCatalogReadModelSelection = dictionaryCatalogReadModelRepository.findById(command.dictionaryId)
        if (!(dictionaryCatalogReadModelSelection != null && dictionaryCatalogReadModelSelection.state == DictionaryStateEnum.Registered && dictionaryCatalogReadModelSelection.dictionaryCode == command.dictionaryCode.value)) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "SELECTION_NOT_ELIGIBLE",
                i18nKey = "errors.dictionarymaintenance.addDictionaryValue.dictionaryCatalog.notEligible",
                args = mapOf(
                    "command" to "Add Dictionary Value",
                    "projection" to "Dictionary Catalog",
                    "field" to "dictionaryId",
                    "profile" to null
                ),
                message = "Dictionary Catalog selection is not eligible."
            )
        }
        eventAppender.append(decision.decide(command, dictionaryValueDictionaryCodeValueCodeReservation))

    }
}
