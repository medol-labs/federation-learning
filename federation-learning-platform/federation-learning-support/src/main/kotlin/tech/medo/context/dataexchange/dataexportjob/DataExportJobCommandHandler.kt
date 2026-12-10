package tech.medo.dataexchange.dataexportjob

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.springframework.stereotype.Component
import tech.medo.dataexchange.dataexportjob.RequestDataExportCommand







@Component
class DataExportJobCommandHandler(
    private val decision: DataExportJobDecision
) {
    @CommandHandler
    fun handle(
        command: RequestDataExportCommand,
        eventAppender: EventAppender
    ) {

        eventAppender.append(decision.decide(command))

    }
}
