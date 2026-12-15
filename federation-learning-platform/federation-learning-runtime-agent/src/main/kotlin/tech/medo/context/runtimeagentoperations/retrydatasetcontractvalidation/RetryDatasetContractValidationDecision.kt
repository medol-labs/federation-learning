package tech.medo.runtimeagentoperations.retrydatasetcontractvalidation

import tech.medo.runtimeagentoperations.retrydatasetcontractvalidation.RetryDatasetContractValidationCommand

import tech.medo.runtimeagentoperations.retrydatasetcontractvalidation.RetryDatasetContractValidationResult
import tech.medo.runtimeagentoperations.events.DatasetContractRevalidatedEvent
import tech.medo.runtimeagentoperations.events.DatasetContractRevalidationFailedEvent
import tech.medo.runtimeagentoperations.dataset.DatasetState


import tech.medo.runtimeagentoperations.domain.states.DatasetStateEnum


interface RetryDatasetContractValidationDecision {
    fun decide(command: RetryDatasetContractValidationCommand, state: DatasetState, portResult: RetryDatasetContractValidationResult, now: java.time.LocalDateTime): List<Any> {
        if (state.currentState != DatasetStateEnum.ContractValidationFailed) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.runtimeagentoperations.retryDatasetContractValidation.requiresState",
                args = mapOf(
                    "command" to "RetryDatasetContractValidation",
                    "aggregate" to "Dataset",
                    "expectedState" to "ContractValidationFailed",
                    "actualState" to state.currentState.toString()
                ),
                message = "RetryDatasetContractValidation requires Dataset to be ContractValidationFailed."
            )
        }
        return when (portResult) {
                    is RetryDatasetContractValidationResult.Succeeded -> listOf(
            DatasetContractRevalidatedEvent(datasetId = command.datasetId, featureSchemaId = command.featureSchemaId, metadataReportId = requireNotNull(state.metadataReportId) { "metadataReportId is required from state." }, schemaCompatible = portResult.schemaCompatible, labelCompatible = portResult.labelCompatible, qualityScore = portResult.qualityScore, nonIidScore = portResult.nonIidScore, organizationId = command.organizationId, datasetName = command.datasetName)
            )
                    is RetryDatasetContractValidationResult.Rejected -> listOf(DatasetContractRevalidationFailedEvent(datasetId = command.datasetId, featureSchemaId = command.featureSchemaId, metadataReportId = requireNotNull(state.metadataReportId) { "metadataReportId is required from state." }, schemaCompatible = portResult.schemaCompatible, labelCompatible = portResult.labelCompatible, qualityScore = portResult.qualityScore, nonIidScore = portResult.nonIidScore, failureReason = portResult.failureReason, organizationId = command.organizationId, datasetName = command.datasetName))
                    is RetryDatasetContractValidationResult.Unavailable -> listOf(DatasetContractRevalidationFailedEvent(datasetId = command.datasetId, featureSchemaId = command.featureSchemaId, metadataReportId = requireNotNull(state.metadataReportId) { "metadataReportId is required from state." }, schemaCompatible = false /* TODO: provide schemaCompatible */, labelCompatible = false /* TODO: provide labelCompatible */, qualityScore = java.math.BigDecimal.ZERO /* TODO: provide qualityScore */, nonIidScore = java.math.BigDecimal.ZERO /* TODO: provide nonIidScore */, failureReason = portResult.failureReason, organizationId = command.organizationId, datasetName = command.datasetName))
                }
    }
}
