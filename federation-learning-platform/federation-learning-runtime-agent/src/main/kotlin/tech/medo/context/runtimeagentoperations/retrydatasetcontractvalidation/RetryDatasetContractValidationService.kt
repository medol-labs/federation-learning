package tech.medo.runtimeagentoperations.retrydatasetcontractvalidation

import java.util.UUID;
import java.math.BigDecimal;

interface RetryDatasetContractValidationService {
    fun supports(input: RetryDatasetContractValidationInput): Boolean = true
    fun execute(input: RetryDatasetContractValidationInput): RetryDatasetContractValidationResult
}

data class RetryDatasetContractValidationInput(
    val datasetId: UUID
)

sealed interface RetryDatasetContractValidationResult {
    data class Succeeded(
        val schemaCompatible: Boolean,
        val labelCompatible: Boolean,
        val qualityScore: BigDecimal,
        val nonIidScore: BigDecimal
    ) : RetryDatasetContractValidationResult


    data class Rejected(
        val schemaCompatible: Boolean,
        val labelCompatible: Boolean,
        val qualityScore: BigDecimal,
        val nonIidScore: BigDecimal,
        val failureReason: String
    ) : RetryDatasetContractValidationResult

    data class Unavailable(
        val failureReason: String
    ) : RetryDatasetContractValidationResult
}
