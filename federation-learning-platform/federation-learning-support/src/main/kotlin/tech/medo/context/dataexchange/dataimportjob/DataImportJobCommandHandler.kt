package tech.medo.dataexchange.dataimportjob

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.springframework.stereotype.Component
import tech.medo.dataexchange.dataimportjob.RequestDataImportCommand







@Component
class DataImportJobCommandHandler(
    private val decision: DataImportJobDecision
) {
    @CommandHandler
    fun handle(
        command: RequestDataImportCommand,
        eventAppender: EventAppender
    ) {

        eventAppender.append(decision.decide(command))

    }
}
