package tech.medo.dataexchange.downloaddataexportfile

import tech.medo.dataexchange.downloaddataexportfile.DownloadDataExportFileCommand


import tech.medo.dataexchange.events.DataExportFileDownloadAuthorizedEvent
import tech.medo.dataexchange.dataexportjob.DataExportJobState


import tech.medo.dataexchange.domain.states.DataExportJobStateEnum


interface DownloadDataExportFileDecision {
    fun decide(command: DownloadDataExportFileCommand, state: DataExportJobState): List<Any> {
        if (state.currentState != DataExportJobStateEnum.Completed) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.dataexchange.downloadDataExportFile.requiresState",
                args = mapOf(
                    "command" to "DownloadDataExportFile",
                    "aggregate" to "DataExportJob",
                    "expectedState" to "Completed",
                    "actualState" to state.currentState.toString()
                ),
                message = "DownloadDataExportFile requires DataExportJob to be Completed."
            )
        }
        return listOf(
            DataExportFileDownloadAuthorizedEvent(dataExportJobId = command.dataExportJobId, fileName = command.fileName, downloadUri = command.downloadUri)
        )
    }
}
