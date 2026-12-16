package tech.medo.dataexchange.downloaddataexportfile

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.axonframework.modelling.annotation.InjectEntity
import org.springframework.stereotype.Component
import tech.medo.dataexchange.downloaddataexportfile.DownloadDataExportFileCommand

import tech.medo.dataexchange.dataexportjob.DataExportJobCatalogReadModelRepository
import tech.medo.dataexchange.domain.states.DataExportJobStateEnum
import tech.medo.dataexchange.dataexportjob.DataExportJobState



@Component
class DownloadDataExportFileCommandHandler(
    private val decision: DownloadDataExportFileDecision,
    private val dataExportJobCatalogReadModelRepository: DataExportJobCatalogReadModelRepository
) {
    @CommandHandler
    fun handle(
        command: DownloadDataExportFileCommand,
        @InjectEntity(idProperty = "dataExportJobId") state: DataExportJobState,
        eventAppender: EventAppender
    ) {

        val dataExportJobCatalogReadModelSelection = dataExportJobCatalogReadModelRepository.findById(command.dataExportJobId)
        if (!(dataExportJobCatalogReadModelSelection != null && dataExportJobCatalogReadModelSelection.state == DataExportJobStateEnum.Completed && dataExportJobCatalogReadModelSelection.fileName == command.fileName && dataExportJobCatalogReadModelSelection.downloadUri == command.downloadUri)) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "SELECTION_NOT_ELIGIBLE",
                i18nKey = "errors.dataexchange.downloadDataExportFile.dataExportJobCatalog.notEligible",
                args = mapOf(
                    "command" to "Download Data Export File",
                    "projection" to "Data Export Job Catalog",
                    "field" to "dataExportJobId",
                    "profile" to "Download Data Export File"
                ),
                message = "Data Export Job Catalog selection is not eligible for Download Data Export File."
            )
        }
        eventAppender.append(decision.decide(command, state))

    }
}
