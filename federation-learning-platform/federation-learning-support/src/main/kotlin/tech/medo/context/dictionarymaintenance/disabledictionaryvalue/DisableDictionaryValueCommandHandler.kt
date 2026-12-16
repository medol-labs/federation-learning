package tech.medo.dictionarymaintenance.disabledictionaryvalue

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.dictionarymaintenance.disabledictionaryvalue.DisableDictionaryValueCommand

import tech.medo.dictionarymaintenance.dictionaryvaluecatalog.DictionaryValueCatalogReadModelRepository
import tech.medo.dictionarymaintenance.domain.states.DictionaryValueStateEnum
import tech.medo.dictionarymaintenance.dictionaryvalue.DictionaryValueState



@Component
class DisableDictionaryValueCommandHandler(
    private val decision: DisableDictionaryValueDecision,
    private val dictionaryValueCatalogReadModelRepository: DictionaryValueCatalogReadModelRepository
) {
    @CommandHandler
    fun handle(
        command: DisableDictionaryValueCommand,
        @InjectEntity(idProperty = "selection") state: DictionaryValueState,
        eventAppender: EventAppender
    ) {

        val dictionaryValueCatalogReadModelSelection = dictionaryValueCatalogReadModelRepository.findById(command.dictionaryValueId)
        if (!(dictionaryValueCatalogReadModelSelection != null && dictionaryValueCatalogReadModelSelection.state == DictionaryValueStateEnum.Active)) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "SELECTION_NOT_ELIGIBLE",
                i18nKey = "errors.dictionarymaintenance.disableDictionaryValue.dictionaryValueCatalog.notEligible",
                args = mapOf(
                    "command" to "Disable Dictionary Value",
                    "projection" to "Dictionary Value Catalog",
                    "field" to "dictionaryValueId",
                    "profile" to null
                ),
                message = "Dictionary Value Catalog selection is not eligible."
            )
        }
        eventAppender.append(decision.decide(command, state))

    }
}
