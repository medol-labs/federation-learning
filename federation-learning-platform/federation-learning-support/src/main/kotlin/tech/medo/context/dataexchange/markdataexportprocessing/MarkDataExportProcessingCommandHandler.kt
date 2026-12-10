package tech.medo.dataexchange.markdataexportprocessing

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.dataexchange.markdataexportprocessing.MarkDataExportProcessingCommand



import tech.medo.dataexchange.dataexportjob.DataExportJobState



@Component
class MarkDataExportProcessingCommandHandler(
    private val decision: MarkDataExportProcessingDecision
) {
    @CommandHandler
    fun handle(
        command: MarkDataExportProcessingCommand,
        @InjectEntity(idProperty = "dataExportJobId") state: DataExportJobState,
        eventAppender: EventAppender
    ) {

        eventAppender.append(decision.decide(command, state))

    }
}
