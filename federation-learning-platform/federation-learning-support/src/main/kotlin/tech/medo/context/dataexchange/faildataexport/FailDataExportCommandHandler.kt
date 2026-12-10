package tech.medo.dataexchange.faildataexport

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.dataexchange.faildataexport.FailDataExportCommand



import tech.medo.dataexchange.dataexportjob.DataExportJobState



@Component
class FailDataExportCommandHandler(
    private val decision: FailDataExportDecision
) {
    @CommandHandler
    fun handle(
        command: FailDataExportCommand,
        @InjectEntity(idProperty = "dataExportJobId") state: DataExportJobState,
        eventAppender: EventAppender
    ) {

        eventAppender.append(decision.decide(command, state))

    }
}
