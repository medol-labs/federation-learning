package tech.medo.identityaccessmanagement.deactivateuseraccount

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.identityaccessmanagement.deactivateuseraccount.DeactivateUserAccountCommand

import tech.medo.identityaccessmanagement.useraccountcatalogs.UserAccountCatalogReadModelRepository
import tech.medo.identityaccessmanagement.domain.states.UserAccountStateEnum
import tech.medo.identityaccessmanagement.useraccount.UserAccountState



@Component
class DeactivateUserAccountCommandHandler(
    private val decision: DeactivateUserAccountDecision,
    private val userAccountCatalogReadModelRepository: UserAccountCatalogReadModelRepository
) {
    @CommandHandler
    fun handle(
        command: DeactivateUserAccountCommand,
        @InjectEntity(idProperty = "userAccountId") state: UserAccountState,
        eventAppender: EventAppender
    ) {

        val userAccountCatalogReadModelSelection = userAccountCatalogReadModelRepository.findById(command.userAccountId)
        if (!(userAccountCatalogReadModelSelection != null && userAccountCatalogReadModelSelection.state == UserAccountStateEnum.Active)) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "SELECTION_NOT_ELIGIBLE",
                i18nKey = "errors.identityaccessmanagement.deactivateUserAccount.userAccountCatalog.notEligible",
                args = mapOf(
                    "command" to "Deactivate User Account",
                    "projection" to "User Account Catalog",
                    "field" to "userAccountId",
                    "profile" to null
                ),
                message = "User Account Catalog selection is not eligible."
            )
        }
        eventAppender.append(decision.decide(command, state))

    }
}
