package tech.medo.fileupload.downloadfile

import tech.medo.fileupload.downloadfile.DownloadFileCommand

import tech.medo.fileupload.downloadfile.DownloadFileResult
import tech.medo.fileupload.events.FileDownloadAuthorizedEvent
import tech.medo.fileupload.uploadedfile.UploadedFileState


import tech.medo.fileupload.domain.states.UploadedFileStateEnum


interface DownloadFileDecision {
    fun decide(command: DownloadFileCommand, state: UploadedFileState, portResult: DownloadFileResult): List<Any> {
        if (state.currentState !in setOf(UploadedFileStateEnum.Available, UploadedFileStateEnum.Referenced)) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.fileupload.downloadFile.requiresState",
                args = mapOf(
                    "command" to "DownloadFile",
                    "aggregate" to "UploadedFile",
                    "expectedState" to "Available, Referenced",
                    "actualState" to state.currentState.toString()
                ),
                message = "DownloadFile requires UploadedFile to be Available, Referenced."
            )
        }
        return when (portResult) {
                    is DownloadFileResult.Succeeded -> listOf(
            FileDownloadAuthorizedEvent(fileId = command.fileId, originalFileName = portResult.originalFileName, contentType = portResult.contentType, sizeBytes = portResult.sizeBytes, downloadUri = portResult.downloadUri)
            )
                }
    }
}
