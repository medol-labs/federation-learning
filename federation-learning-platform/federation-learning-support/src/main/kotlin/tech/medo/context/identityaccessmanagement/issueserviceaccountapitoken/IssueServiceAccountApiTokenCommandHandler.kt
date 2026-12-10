package tech.medo.identityaccessmanagement.issueserviceaccountapitoken

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.springframework.stereotype.Component
import tech.medo.identityaccessmanagement.issueserviceaccountapitoken.IssueServiceAccountApiTokenCommand
import tech.medo.identityaccessmanagement.issueserviceaccountapitoken.IssueServiceAccountApiTokenInput
import tech.medo.identityaccessmanagement.issueserviceaccountapitoken.IssueServiceAccountApiTokenService
import tech.medo.identityaccessmanagement.useraccountcatalogs.UserAccountCatalogReadModelRepository
import tech.medo.identityaccessmanagement.domain.states.UserAccountStateEnum




@Component
class IssueServiceAccountApiTokenCommandHandler(
    private val decision: IssueServiceAccountApiTokenDecision,
    private val issueServiceAccountApiTokenService: IssueServiceAccountApiTokenService,
    private val userAccountCatalogReadModelRepository: UserAccountCatalogReadModelRepository
) {
    @CommandHandler
    fun handle(
        command: IssueServiceAccountApiTokenCommand,
        eventAppender: EventAppender
    ): IssueServiceAccountApiTokenResult {

        val userAccountCatalogReadModelSelection = userAccountCatalogReadModelRepository.findById(command.userAccountId)
        if (!(userAccountCatalogReadModelSelection != null && userAccountCatalogReadModelSelection.state == UserAccountStateEnum.Active)) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "SELECTION_NOT_ELIGIBLE",
                i18nKey = "errors.identityaccessmanagement.issueServiceAccountApiToken.userAccountCatalog.notEligible",
                args = mapOf(
                    "command" to "Issue Service Account Api Token",
                    "projection" to "User Account Catalog",
                    "field" to "userAccountId",
                    "profile" to null
                ),
                message = "User Account Catalog selection is not eligible."
            )
        }
        val input = IssueServiceAccountApiTokenInput(apiTokenId = command.apiTokenId, userAccountId = command.userAccountId, tokenName = command.tokenName)
        val portResult = issueServiceAccountApiTokenService.execute(input)

        eventAppender.append(decision.decide(command, portResult))
        return portResult

    }
}
