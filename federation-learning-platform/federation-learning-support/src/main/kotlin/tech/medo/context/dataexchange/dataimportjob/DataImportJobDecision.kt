package tech.medo.dataexchange.dataimportjob

import tech.medo.dataexchange.dataimportjob.RequestDataImportCommand


import tech.medo.dataexchange.events.DataImportRequestedEvent





interface DataImportJobDecision {
    fun decide(command: RequestDataImportCommand): List<Any> {
        if (!(command.status == "REQUESTED")) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_ASSERTION_FAILED",
                i18nKey = "errors.commandAssertionFailed",
                args = mapOf("command" to "RequestDataImport", "expression" to "assert RequestDataImport.status == \"REQUESTED\""),
                message = "Status does not match the operation."
            )
        }
        return listOf(
            DataImportRequestedEvent(dataImportJobId = command.dataImportJobId, commandName = command.commandName, resourceName = command.resourceName, originalFileName = command.originalFileName, filePath = command.filePath, requestedLocale = command.requestedLocale, requestedAt = command.requestedAt, requestHash = command.requestHash, status = command.status)
        )
    }
}
