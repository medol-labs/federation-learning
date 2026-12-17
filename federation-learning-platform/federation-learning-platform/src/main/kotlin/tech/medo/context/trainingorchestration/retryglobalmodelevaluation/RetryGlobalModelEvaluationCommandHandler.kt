package tech.medo.trainingorchestration.retryglobalmodelevaluation

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.trainingorchestration.retryglobalmodelevaluation.RetryGlobalModelEvaluationCommand



import tech.medo.trainingorchestration.traininground.TrainingRoundState



@Component
class RetryGlobalModelEvaluationCommandHandler(
    private val decision: RetryGlobalModelEvaluationDecision
) {
    @CommandHandler
    fun handle(
        command: RetryGlobalModelEvaluationCommand,
        @InjectEntity(idProperty = "roundId") state: TrainingRoundState,
        eventAppender: EventAppender
    ) {

        eventAppender.append(decision.decide(command, state))

    }
}
