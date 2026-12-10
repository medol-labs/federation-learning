package tech.medo.dataexchange.faildataimport

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.dataexchange.faildataimport.FailDataImportCommand



import tech.medo.dataexchange.dataimportjob.DataImportJobState



@Component
class FailDataImportCommandHandler(
    private val decision: FailDataImportDecision
) {
    @CommandHandler
    fun handle(
        command: FailDataImportCommand,
        @InjectEntity(idProperty = "dataImportJobId") state: DataImportJobState,
        eventAppender: EventAppender
    ) {

        eventAppender.append(decision.decide(command, state))

    }
}
