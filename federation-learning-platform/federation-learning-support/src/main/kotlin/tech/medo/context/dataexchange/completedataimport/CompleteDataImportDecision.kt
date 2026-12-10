package tech.medo.dataexchange.completedataimport

import tech.medo.dataexchange.completedataimport.CompleteDataImportCommand


import tech.medo.dataexchange.events.DataImportCompletedEvent
import tech.medo.dataexchange.dataimportjob.DataImportJobState


import tech.medo.dataexchange.domain.states.DataImportJobStateEnum


interface CompleteDataImportDecision {
    fun decide(command: CompleteDataImportCommand, state: DataImportJobState): List<Any> {
        if (state.currentState != DataImportJobStateEnum.Processing) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.dataexchange.completeDataImport.requiresState",
                args = mapOf(
                    "command" to "CompleteDataImport",
                    "aggregate" to "DataImportJob",
                    "expectedState" to "Processing",
                    "actualState" to state.currentState.toString()
                ),
                message = "CompleteDataImport requires DataImportJob to be Processing."
            )
        }
        if (!(command.status == "COMPLETED")) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_ASSERTION_FAILED",
                i18nKey = "errors.commandAssertionFailed",
                args = mapOf("command" to "CompleteDataImport", "expression" to "assert CompleteDataImport.status == \"COMPLETED\""),
                message = "Status does not match the operation."
            )
        }
        return listOf(
            DataImportCompletedEvent(dataImportJobId = command.dataImportJobId, totalRows = command.totalRows, successRows = command.successRows, failedRows = command.failedRows, failureIndexPath = command.failureIndexPath, status = command.status)
        )
    }
}
