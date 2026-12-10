package tech.medo.modelrepository.downloadmodelartifact

import tech.medo.modelrepository.downloadmodelartifact.DownloadModelArtifactCommand

import tech.medo.modelrepository.downloadmodelartifact.DownloadModelArtifactResult
import tech.medo.modelrepository.events.ModelArtifactDownloadAuthorizedEvent
import tech.medo.modelrepository.modelartifact.ModelArtifactState


import tech.medo.modelrepository.domain.states.ModelArtifactStateEnum


interface DownloadModelArtifactDecision {
    fun decide(command: DownloadModelArtifactCommand, state: ModelArtifactState, portResult: DownloadModelArtifactResult): List<Any> {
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
        return when (portResult) {
                    is DownloadModelArtifactResult.Succeeded -> listOf(
            ModelArtifactDownloadAuthorizedEvent(modelId = command.modelId, modelName = command.modelName, modelVersion = command.modelVersion, modelFormat = portResult.modelFormat, modelArtifactDigest = portResult.modelArtifactDigest, downloadUri = portResult.downloadUri)
            )
                }
    }
}
