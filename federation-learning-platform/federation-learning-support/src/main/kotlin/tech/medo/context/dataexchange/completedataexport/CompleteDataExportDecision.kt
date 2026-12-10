package tech.medo.dataexchange.completedataexport

import tech.medo.dataexchange.completedataexport.CompleteDataExportCommand


import tech.medo.dataexchange.events.DataExportCompletedEvent
import tech.medo.dataexchange.dataexportjob.DataExportJobState


import tech.medo.dataexchange.domain.states.DataExportJobStateEnum


interface CompleteDataExportDecision {
    fun decide(command: CompleteDataExportCommand, state: DataExportJobState): List<Any> {
        if (state.currentState != DataExportJobStateEnum.Processing) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.dataexchange.completeDataExport.requiresState",
                args = mapOf(
                    "command" to "CompleteDataExport",
                    "aggregate" to "DataExportJob",
                    "expectedState" to "Processing",
                    "actualState" to state.currentState.toString()
                ),
                message = "CompleteDataExport requires DataExportJob to be Processing."
            )
        }
        if (!(command.status == "COMPLETED")) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_ASSERTION_FAILED",
                i18nKey = "errors.commandAssertionFailed",
                args = mapOf("command" to "CompleteDataExport", "expression" to "assert CompleteDataExport.status == \"COMPLETED\""),
                message = "Status does not match the operation."
            )
        }
        return listOf(
            DataExportCompletedEvent(dataExportJobId = command.dataExportJobId, fileName = command.fileName, filePath = command.filePath, downloadUri = command.downloadUri, rowCount = command.rowCount, status = command.status)
        )
    }
}
