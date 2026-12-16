package tech.medo.fileupload.expirefile

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.fileupload.expirefile.ExpireFileCommand

import tech.medo.fileupload.uploadedfilecatalog.UploadedFileCatalogReadModelRepository
import tech.medo.fileupload.domain.states.UploadedFileStateEnum
import tech.medo.fileupload.uploadedfile.UploadedFileState



@Component
class ExpireFileCommandHandler(
    private val decision: ExpireFileDecision,
    private val uploadedFileCatalogReadModelRepository: UploadedFileCatalogReadModelRepository
) {
    @CommandHandler
    fun handle(
        command: ExpireFileCommand,
        @InjectEntity(idProperty = "fileId") state: UploadedFileState,
        eventAppender: EventAppender
    ) {

        val uploadedFileCatalogReadModelSelection = uploadedFileCatalogReadModelRepository.findById(command.fileId)
        if (!(uploadedFileCatalogReadModelSelection != null && uploadedFileCatalogReadModelSelection.state == UploadedFileStateEnum.Available && uploadedFileCatalogReadModelSelection.expiresAt == command.expiredAt)) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "SELECTION_NOT_ELIGIBLE",
                i18nKey = "errors.fileupload.expireFile.uploadedFileCatalog.notEligible",
                args = mapOf(
                    "command" to "Expire File",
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
