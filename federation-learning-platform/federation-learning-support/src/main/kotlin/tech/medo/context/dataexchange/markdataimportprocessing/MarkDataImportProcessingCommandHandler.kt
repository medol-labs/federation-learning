package tech.medo.dataexchange.markdataimportprocessing

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.dataexchange.markdataimportprocessing.MarkDataImportProcessingCommand



import tech.medo.dataexchange.dataimportjob.DataImportJobState



@Component
class MarkDataImportProcessingCommandHandler(
    private val decision: MarkDataImportProcessingDecision
) {
    @CommandHandler
    fun handle(
        command: MarkDataImportProcessingCommand,
        @InjectEntity(idProperty = "dataImportJobId") state: DataImportJobState,
        eventAppender: EventAppender
    ) {

        eventAppender.append(decision.decide(command, state))

    }
}
