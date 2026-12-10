package tech.medo.dataexchange.dataexportjob

import tech.medo.dataexchange.dataexportjob.RequestDataExportCommand


import tech.medo.dataexchange.events.DataExportRequestedEvent





interface DataExportJobDecision {
    fun decide(command: RequestDataExportCommand): List<Any> {
        if (!(command.status == "REQUESTED")) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_ASSERTION_FAILED",
                i18nKey = "errors.commandAssertionFailed",
                args = mapOf("command" to "RequestDataExport", "expression" to "assert RequestDataExport.status == \"REQUESTED\""),
                message = "Status does not match the operation."
            )
        }
        return listOf(
            DataExportRequestedEvent(dataExportJobId = command.dataExportJobId, resourceName = command.resourceName, criteriaJson = command.criteriaJson, sortJson = command.sortJson, columnsJson = command.columnsJson, requestedLocale = command.requestedLocale, requestedAt = command.requestedAt, snapshotUpperBound = command.snapshotUpperBound, requestHash = command.requestHash, fileName = command.fileName, status = command.status)
        )
    }
}
