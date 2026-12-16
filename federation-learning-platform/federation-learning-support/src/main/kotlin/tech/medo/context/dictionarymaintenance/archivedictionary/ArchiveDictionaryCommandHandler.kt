package tech.medo.dictionarymaintenance.archivedictionary

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.dictionarymaintenance.archivedictionary.ArchiveDictionaryCommand

import tech.medo.dictionarymaintenance.dictionarycatalog.DictionaryCatalogReadModelRepository
import tech.medo.dictionarymaintenance.domain.states.DictionaryStateEnum
import tech.medo.dictionarymaintenance.dictionary.DictionaryState



@Component
class ArchiveDictionaryCommandHandler(
    private val decision: ArchiveDictionaryDecision,
    private val dictionaryCatalogReadModelRepository: DictionaryCatalogReadModelRepository
) {
    @CommandHandler
    fun handle(
        command: ArchiveDictionaryCommand,
        @InjectEntity(idProperty = "dictionaryCode") state: DictionaryState,
        eventAppender: EventAppender
    ) {

        val dictionaryCatalogReadModelSelection = dictionaryCatalogReadModelRepository.findById(command.dictionaryId)
        if (!(dictionaryCatalogReadModelSelection != null && dictionaryCatalogReadModelSelection.state == DictionaryStateEnum.Registered)) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "SELECTION_NOT_ELIGIBLE",
                i18nKey = "errors.dictionarymaintenance.archiveDictionary.dictionaryCatalog.notEligible",
                args = mapOf(
                    "command" to "Archive Dictionary",
                    "projection" to "Dictionary Catalog",
                    "field" to "dictionaryId",
                    "profile" to null
                ),
                message = "Dictionary Catalog selection is not eligible."
            )
        }
        eventAppender.append(decision.decide(command, state))

    }
}
