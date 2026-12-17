package tech.medo.trainingorchestration.retryglobalmodelevaluation

import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.axonframework.messaging.commandhandling.gateway.CommandGateway
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.CrossOrigin
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import tech.medo.shared.application.metadata.MetadataFactory


import java.util.concurrent.CompletableFuture

@CrossOrigin
@RestController
@RequestMapping("/traininground")
class RetryGlobalModelEvaluationResource(
    private val commandGateway: CommandGateway
) {
    @PreAuthorize("hasAuthority('*:*') or hasAuthority('retry_global_model_evaluation:execute')")
    @PostMapping("/retryglobalmodelevaluation")
    fun RetryGlobalModelEvaluation(
        @Valid @RequestBody command: RetryGlobalModelEvaluationCommand,
        request: HttpServletRequest
    ): CompletableFuture<RetryGlobalModelEvaluationCommand> =
        commandGateway.send(command, MetadataFactory.from(request)).resultMessage.thenApply { command }
}
