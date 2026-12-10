package tech.medo.dataexchange.markdataexportprocessing

import tech.medo.dataexchange.markdataexportprocessing.MarkDataExportProcessingCommand


import tech.medo.dataexchange.events.DataExportProcessingStartedEvent
import tech.medo.dataexchange.dataexportjob.DataExportJobState


import tech.medo.dataexchange.domain.states.DataExportJobStateEnum


interface MarkDataExportProcessingDecision {
    fun decide(command: MarkDataExportProcessingCommand, state: DataExportJobState): List<Any> {
        if (state.currentState != DataExportJobStateEnum.Requested) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.dataexchange.markDataExportProcessing.requiresState",
                args = mapOf(
                    "command" to "MarkDataExportProcessing",
                    "aggregate" to "DataExportJob",
                    "expectedState" to "Requested",
                    "actualState" to state.currentState.toString()
                ),
                message = "MarkDataExportProcessing requires DataExportJob to be Requested."
            )
        }
        if (!(command.status == "PROCESSING")) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_ASSERTION_FAILED",
                i18nKey = "errors.commandAssertionFailed",
                args = mapOf("command" to "MarkDataExportProcessing", "expression" to "assert MarkDataExportProcessing.status == \"PROCESSING\""),
                message = "Status does not match the operation."
            )
        }
        return listOf(
            DataExportProcessingStartedEvent(dataExportJobId = command.dataExportJobId, status = command.status)
        )
    }
}
