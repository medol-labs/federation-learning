package tech.medo.identityaccessmanagement.generateuseraccountloginpassword

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.identityaccessmanagement.generateuseraccountloginpassword.GenerateUserAccountLoginPasswordCommand
import tech.medo.identityaccessmanagement.generateuseraccountloginpassword.GenerateUserAccountLoginPasswordInput
import tech.medo.identityaccessmanagement.generateuseraccountloginpassword.GenerateUserAccountLoginPasswordService
import tech.medo.identityaccessmanagement.useraccountcatalogs.UserAccountCatalogReadModelRepository
import tech.medo.identityaccessmanagement.domain.states.UserAccountStateEnum
import tech.medo.identityaccessmanagement.useraccount.UserAccountState



@Component
class GenerateUserAccountLoginPasswordCommandHandler(
    private val decision: GenerateUserAccountLoginPasswordDecision,
    private val generateUserAccountLoginPasswordService: GenerateUserAccountLoginPasswordService,
    private val userAccountCatalogReadModelRepository: UserAccountCatalogReadModelRepository
) {
    @CommandHandler
    fun handle(
        command: GenerateUserAccountLoginPasswordCommand,
        @InjectEntity(idProperty = "userAccountId") state: UserAccountState,
        eventAppender: EventAppender
    ): GenerateUserAccountLoginPasswordResult {

        val userAccountCatalogReadModelSelection = userAccountCatalogReadModelRepository.findById(command.userAccountId)
        if (!(userAccountCatalogReadModelSelection != null && userAccountCatalogReadModelSelection.state == UserAccountStateEnum.Active)) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "SELECTION_NOT_ELIGIBLE",
                i18nKey = "errors.identityaccessmanagement.generateUserAccountLoginPassword.userAccountCatalog.notEligible",
                args = mapOf(
                    "command" to "Generate User Account Login Password",
                    "projection" to "User Account Catalog",
                    "field" to "userAccountId",
                    "profile" to null
                ),
                message = "User Account Catalog selection is not eligible."
            )
        }
        if (state.currentState != UserAccountStateEnum.Active) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.identityaccessmanagement.generateUserAccountLoginPassword.requiresState",
                args = mapOf(
                    "command" to "GenerateUserAccountLoginPassword",
                    "aggregate" to "UserAccount",
                    "expectedState" to "Active",
                    "actualState" to state.currentState.toString()
                ),
                message = "GenerateUserAccountLoginPassword requires UserAccount to be Active."
            )
        }
        val input = GenerateUserAccountLoginPasswordInput(userAccountId = command.userAccountId, passwordResetRequired = command.passwordResetRequired)
        val portResult = generateUserAccountLoginPasswordService.execute(input)

        eventAppender.append(decision.decide(command, state, portResult))
        return portResult

    }
}
