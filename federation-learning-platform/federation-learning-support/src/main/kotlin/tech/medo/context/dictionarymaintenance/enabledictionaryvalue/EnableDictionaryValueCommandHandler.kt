package tech.medo.dictionarymaintenance.enabledictionaryvalue

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.dictionarymaintenance.enabledictionaryvalue.EnableDictionaryValueCommand

import tech.medo.dictionarymaintenance.dictionaryvaluecatalog.DictionaryValueCatalogReadModelRepository
import tech.medo.dictionarymaintenance.domain.states.DictionaryValueStateEnum
import tech.medo.dictionarymaintenance.dictionaryvalue.DictionaryValueState



@Component
class EnableDictionaryValueCommandHandler(
    private val decision: EnableDictionaryValueDecision,
    private val dictionaryValueCatalogReadModelRepository: DictionaryValueCatalogReadModelRepository
) {
    @CommandHandler
    fun handle(
        command: EnableDictionaryValueCommand,
        @InjectEntity(idProperty = "selection") state: DictionaryValueState,
        eventAppender: EventAppender
    ) {

        val dictionaryValueCatalogReadModelSelection = dictionaryValueCatalogReadModelRepository.findById(command.dictionaryValueId)
        if (!(dictionaryValueCatalogReadModelSelection != null && dictionaryValueCatalogReadModelSelection.state == DictionaryValueStateEnum.Disabled)) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "SELECTION_NOT_ELIGIBLE",
                i18nKey = "errors.dictionarymaintenance.enableDictionaryValue.dictionaryValueCatalog.notEligible",
                args = mapOf(
                    "command" to "Enable Dictionary Value",
                    "projection" to "Dictionary Value Catalog",
                    "field" to "dictionaryValueId",
                    "profile" to "Enable Dictionary Value"
                ),
                message = "Dictionary Value Catalog selection is not eligible for Enable Dictionary Value."
            )
        }
        eventAppender.append(decision.decide(command, state))

    }
}
