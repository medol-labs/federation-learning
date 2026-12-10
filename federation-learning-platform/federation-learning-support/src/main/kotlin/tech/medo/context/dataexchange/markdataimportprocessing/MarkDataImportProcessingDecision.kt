package tech.medo.dataexchange.markdataimportprocessing

import tech.medo.dataexchange.markdataimportprocessing.MarkDataImportProcessingCommand


import tech.medo.dataexchange.events.DataImportProcessingStartedEvent
import tech.medo.dataexchange.dataimportjob.DataImportJobState


import tech.medo.dataexchange.domain.states.DataImportJobStateEnum


interface MarkDataImportProcessingDecision {
    fun decide(command: MarkDataImportProcessingCommand, state: DataImportJobState): List<Any> {
        if (state.currentState != DataImportJobStateEnum.Requested) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.dataexchange.markDataImportProcessing.requiresState",
                args = mapOf(
                    "command" to "MarkDataImportProcessing",
                    "aggregate" to "DataImportJob",
                    "expectedState" to "Requested",
                    "actualState" to state.currentState.toString()
                ),
                message = "MarkDataImportProcessing requires DataImportJob to be Requested."
            )
        }
        if (!(command.status == "PROCESSING")) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_ASSERTION_FAILED",
                i18nKey = "errors.commandAssertionFailed",
                args = mapOf("command" to "MarkDataImportProcessing", "expression" to "assert MarkDataImportProcessing.status == \"PROCESSING\""),
                message = "Status does not match the operation."
            )
        }
        return listOf(
            DataImportProcessingStartedEvent(dataImportJobId = command.dataImportJobId, totalRows = command.totalRows, status = command.status)
        )
    }
}
