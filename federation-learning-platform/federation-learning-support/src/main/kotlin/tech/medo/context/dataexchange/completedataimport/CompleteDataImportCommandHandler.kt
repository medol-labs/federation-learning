package tech.medo.dataexchange.completedataimport

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.dataexchange.completedataimport.CompleteDataImportCommand



import tech.medo.dataexchange.dataimportjob.DataImportJobState



@Component
class CompleteDataImportCommandHandler(
    private val decision: CompleteDataImportDecision
) {
    @CommandHandler
    fun handle(
        command: CompleteDataImportCommand,
        @InjectEntity(idProperty = "dataImportJobId") state: DataImportJobState,
        eventAppender: EventAppender
    ) {

        eventAppender.append(decision.decide(command, state))

    }
}
