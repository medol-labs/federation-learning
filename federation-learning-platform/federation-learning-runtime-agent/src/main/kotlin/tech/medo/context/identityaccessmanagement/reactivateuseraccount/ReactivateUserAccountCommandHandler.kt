package tech.medo.identityaccessmanagement.reactivateuseraccount

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.identityaccessmanagement.reactivateuseraccount.ReactivateUserAccountCommand



import tech.medo.identityaccessmanagement.useraccount.UserAccountState



@Component
class ReactivateUserAccountCommandHandler(
    private val decision: ReactivateUserAccountDecision
) {
    @CommandHandler
    fun handle(
        command: ReactivateUserAccountCommand,
        @InjectEntity(idProperty = "userAccountId") state: UserAccountState,
        eventAppender: EventAppender
    ) {

        eventAppender.append(decision.decide(command, state))

    }
}
