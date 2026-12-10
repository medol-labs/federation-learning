package tech.medo.fileupload.downloadfile

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.fileupload.downloadfile.DownloadFileCommand
import tech.medo.fileupload.downloadfile.DownloadFileInput
import tech.medo.fileupload.downloadfile.DownloadFileService


import tech.medo.fileupload.uploadedfile.UploadedFileState
import tech.medo.fileupload.domain.states.UploadedFileStateEnum


@Component
class DownloadFileCommandHandler(
    private val decision: DownloadFileDecision,
    private val downloadFileService: DownloadFileService
) {
    @CommandHandler
    fun handle(
        command: DownloadFileCommand,
        @InjectEntity(idProperty = "fileId") state: UploadedFileState,
        eventAppender: EventAppender
    ) {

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
        val input = DownloadFileInput(fileId = command.fileId)
        val portResult = downloadFileService.execute(input)

        eventAppender.append(decision.decide(command, state, portResult))

    }
}
