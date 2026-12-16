package tech.medo.fileupload.discardfile

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.fileupload.discardfile.DiscardFileCommand

import tech.medo.fileupload.uploadedfilecatalog.UploadedFileCatalogReadModelRepository
import tech.medo.fileupload.domain.states.UploadedFileStateEnum
import tech.medo.fileupload.uploadedfile.UploadedFileState



@Component
class DiscardFileCommandHandler(
    private val decision: DiscardFileDecision,
    private val uploadedFileCatalogReadModelRepository: UploadedFileCatalogReadModelRepository
) {
    @CommandHandler
    fun handle(
        command: DiscardFileCommand,
        @InjectEntity(idProperty = "fileId") state: UploadedFileState,
        eventAppender: EventAppender
    ) {

        val uploadedFileCatalogReadModelSelection = uploadedFileCatalogReadModelRepository.findById(command.fileId)
        if (!(uploadedFileCatalogReadModelSelection != null && uploadedFileCatalogReadModelSelection.state == UploadedFileStateEnum.Available)) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "SELECTION_NOT_ELIGIBLE",
                i18nKey = "errors.fileupload.discardFile.uploadedFileCatalog.notEligible",
                args = mapOf(
                    "command" to "Discard File",
                    "projection" to "Uploaded File Catalog",
                    "field" to "fileId",
                    "profile" to null
                ),
                message = "Uploaded File Catalog selection is not eligible."
            )
        }
        eventAppender.append(decision.decide(command, state))

    }
}
