package tech.medo.dataexchange.faildataimport

import tech.medo.dataexchange.faildataimport.FailDataImportCommand


import tech.medo.dataexchange.events.DataImportFailedEvent
import tech.medo.dataexchange.dataimportjob.DataImportJobState


import tech.medo.dataexchange.domain.states.DataImportJobStateEnum


interface FailDataImportDecision {
    fun decide(command: FailDataImportCommand, state: DataImportJobState): List<Any> {
        if (state.currentState !in setOf(DataImportJobStateEnum.Requested, DataImportJobStateEnum.Processing)) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.dataexchange.failDataImport.requiresState",
                args = mapOf(
                    "command" to "FailDataImport",
                    "aggregate" to "DataImportJob",
                    "expectedState" to "Requested, Processing",
                    "actualState" to state.currentState.toString()
                ),
                message = "FailDataImport requires DataImportJob to be Requested, Processing."
            )
        }
        if (!(command.status == "FAILED")) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_ASSERTION_FAILED",
                i18nKey = "errors.commandAssertionFailed",
                args = mapOf("command" to "FailDataImport", "expression" to "assert FailDataImport.status == \"FAILED\""),
                message = "Status does not match the operation."
            )
        }
        return listOf(
            DataImportFailedEvent(dataImportJobId = command.dataImportJobId, errorMessage = command.errorMessage, status = command.status)
        )
    }
}
