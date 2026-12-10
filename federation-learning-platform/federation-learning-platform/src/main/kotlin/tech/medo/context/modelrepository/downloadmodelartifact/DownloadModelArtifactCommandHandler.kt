package tech.medo.modelrepository.downloadmodelartifact

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.modelrepository.downloadmodelartifact.DownloadModelArtifactCommand
import tech.medo.modelrepository.downloadmodelartifact.DownloadModelArtifactInput
import tech.medo.modelrepository.downloadmodelartifact.DownloadModelArtifactService


import tech.medo.modelrepository.modelartifact.ModelArtifactState
import tech.medo.modelrepository.domain.states.ModelArtifactStateEnum


@Component
class DownloadModelArtifactCommandHandler(
    private val decision: DownloadModelArtifactDecision,
    private val downloadModelArtifactService: DownloadModelArtifactService
) {
    @CommandHandler
    fun handle(
        command: DownloadModelArtifactCommand,
        @InjectEntity(idProperty = "selection") state: ModelArtifactState,
        eventAppender: EventAppender
    ) {

        if (state.currentState != ModelArtifactStateEnum.Registered) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.modelrepository.downloadModelArtifact.requiresState",
                args = mapOf(
                    "command" to "DownloadModelArtifact",
                    "aggregate" to "ModelArtifact",
                    "expectedState" to "Registered",
                    "actualState" to state.currentState.toString()
                ),
                message = "DownloadModelArtifact requires ModelArtifact to be Registered."
            )
        }
        val input = DownloadModelArtifactInput(modelId = command.modelId)
        val portResult = downloadModelArtifactService.execute(input)

        eventAppender.append(decision.decide(command, state, portResult))

    }
}
