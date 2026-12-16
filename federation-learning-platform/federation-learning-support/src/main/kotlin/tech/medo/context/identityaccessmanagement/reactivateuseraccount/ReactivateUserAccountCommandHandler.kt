package tech.medo.identityaccessmanagement.reactivateuseraccount

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.identityaccessmanagement.reactivateuseraccount.ReactivateUserAccountCommand

import tech.medo.identityaccessmanagement.useraccountcatalogs.UserAccountCatalogReadModelRepository
import tech.medo.identityaccessmanagement.domain.states.UserAccountStateEnum
import tech.medo.identityaccessmanagement.useraccount.UserAccountState



@Component
class ReactivateUserAccountCommandHandler(
    private val decision: ReactivateUserAccountDecision,
    private val userAccountCatalogReadModelRepository: UserAccountCatalogReadModelRepository
) {
    @CommandHandler
    fun handle(
        command: ReactivateUserAccountCommand,
        @InjectEntity(idProperty = "userAccountId") state: UserAccountState,
        eventAppender: EventAppender
    ) {

        val userAccountCatalogReadModelSelection = userAccountCatalogReadModelRepository.findById(command.userAccountId)
        if (!(userAccountCatalogReadModelSelection != null && userAccountCatalogReadModelSelection.state == UserAccountStateEnum.Deactivated)) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "SELECTION_NOT_ELIGIBLE",
                i18nKey = "errors.identityaccessmanagement.reactivateUserAccount.userAccountCatalog.notEligible",
                args = mapOf(
                    "command" to "Reactivate User Account",
                    "projection" to "User Account Catalog",
                    "field" to "userAccountId",
                    "profile" to "Reactivate User Account"
                ),
                message = "User Account Catalog selection is not eligible for Reactivate User Account."
            )
        }
        eventAppender.append(decision.decide(command, state))

    }
}
