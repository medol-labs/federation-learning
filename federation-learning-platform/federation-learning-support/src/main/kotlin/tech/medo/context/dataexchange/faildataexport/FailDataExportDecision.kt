package tech.medo.dataexchange.faildataexport

import tech.medo.dataexchange.faildataexport.FailDataExportCommand


import tech.medo.dataexchange.events.DataExportFailedEvent
import tech.medo.dataexchange.dataexportjob.DataExportJobState


import tech.medo.dataexchange.domain.states.DataExportJobStateEnum


interface FailDataExportDecision {
    fun decide(command: FailDataExportCommand, state: DataExportJobState): List<Any> {
        if (state.currentState !in setOf(DataExportJobStateEnum.Requested, DataExportJobStateEnum.Processing)) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.dataexchange.failDataExport.requiresState",
                args = mapOf(
                    "command" to "FailDataExport",
                    "aggregate" to "DataExportJob",
                    "expectedState" to "Requested, Processing",
                    "actualState" to state.currentState.toString()
                ),
                message = "FailDataExport requires DataExportJob to be Requested, Processing."
            )
        }
        if (!(command.status == "FAILED")) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_ASSERTION_FAILED",
                i18nKey = "errors.commandAssertionFailed",
                args = mapOf("command" to "FailDataExport", "expression" to "assert FailDataExport.status == \"FAILED\""),
                message = "Status does not match the operation."
            )
        }
        return listOf(
            DataExportFailedEvent(dataExportJobId = command.dataExportJobId, errorMessage = command.errorMessage, status = command.status)
        )
    }
}
