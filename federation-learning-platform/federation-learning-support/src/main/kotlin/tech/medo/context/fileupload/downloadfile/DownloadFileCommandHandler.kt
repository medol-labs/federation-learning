package tech.medo.fileupload.downloadfile

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.fileupload.downloadfile.DownloadFileCommand
import tech.medo.fileupload.downloadfile.DownloadFileInput
import tech.medo.fileupload.downloadfile.DownloadFileService
import tech.medo.fileupload.uploadedfilecatalog.UploadedFileCatalogReadModelRepository
import tech.medo.fileupload.domain.states.UploadedFileStateEnum
import tech.medo.fileupload.uploadedfile.UploadedFileState



@Component
class DownloadFileCommandHandler(
    private val decision: DownloadFileDecision,
    private val downloadFileService: DownloadFileService,
    private val uploadedFileCatalogReadModelRepository: UploadedFileCatalogReadModelRepository
) {
    @CommandHandler
    fun handle(
        command: DownloadFileCommand,
        @InjectEntity(idProperty = "fileId") state: UploadedFileState,
        eventAppender: EventAppender
    ) {

        val uploadedFileCatalogReadModelSelection = uploadedFileCatalogReadModelRepository.findById(command.fileId)
        if (!(uploadedFileCatalogReadModelSelection != null && uploadedFileCatalogReadModelSelection.state != UploadedFileStateEnum.Discarded && uploadedFileCatalogReadModelSelection.state != UploadedFileStateEnum.Expired)) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "SELECTION_NOT_ELIGIBLE",
                i18nKey = "errors.fileupload.downloadFile.uploadedFileCatalog.notEligible",
                args = mapOf(
                    "command" to "Download File",
                    "projection" to "Uploaded File Catalog",
                    "field" to "fileId",
                    "profile" to "Download File"
                ),
                message = "Uploaded File Catalog selection is not eligible for Download File."
            )
        }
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
