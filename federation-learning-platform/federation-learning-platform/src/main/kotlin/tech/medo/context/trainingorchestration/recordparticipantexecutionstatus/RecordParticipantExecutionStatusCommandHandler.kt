package tech.medo.trainingorchestration.recordparticipantexecutionstatus

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.springframework.stereotype.Component
import tech.medo.trainingorchestration.recordparticipantexecutionstatus.RecordParticipantExecutionStatusCommand







@Component
class RecordParticipantExecutionStatusCommandHandler(
    private val decision: RecordParticipantExecutionStatusDecision
) {
    @CommandHandler
    fun handle(
        command: RecordParticipantExecutionStatusCommand,
        eventAppender: EventAppender
    ) {

        eventAppender.append(decision.decide(command))

    }
}
