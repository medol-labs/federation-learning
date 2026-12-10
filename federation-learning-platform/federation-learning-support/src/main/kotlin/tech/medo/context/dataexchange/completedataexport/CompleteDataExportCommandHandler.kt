package tech.medo.dataexchange.completedataexport

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.dataexchange.completedataexport.CompleteDataExportCommand



import tech.medo.dataexchange.dataexportjob.DataExportJobState



@Component
class CompleteDataExportCommandHandler(
    private val decision: CompleteDataExportDecision
) {
    @CommandHandler
    fun handle(
        command: CompleteDataExportCommand,
        @InjectEntity(idProperty = "dataExportJobId") state: DataExportJobState,
        eventAppender: EventAppender
    ) {

        eventAppender.append(decision.decide(command, state))

    }
}
