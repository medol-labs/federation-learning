package tech.medo.datasetgovernance.recordruntimedatasetapproval

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.springframework.stereotype.Component
import tech.medo.datasetgovernance.recordruntimedatasetapproval.RecordRuntimeDatasetApprovalCommand







@Component
class RecordRuntimeDatasetApprovalCommandHandler(
    private val decision: RecordRuntimeDatasetApprovalDecision
) {
    @CommandHandler
    fun handle(
        command: RecordRuntimeDatasetApprovalCommand,
        eventAppender: EventAppender
    ) {

        eventAppender.append(decision.decide(command))

    }
}
