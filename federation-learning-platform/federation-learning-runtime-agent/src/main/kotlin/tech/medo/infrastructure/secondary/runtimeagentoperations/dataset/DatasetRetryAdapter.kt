package tech.medo.infrastructure.secondary.runtimeagentoperations.dataset

import org.springframework.stereotype.Component
import tech.medo.runtimeagentoperations.datasetcapability.DatasetCapabilityReadModelRepository
import tech.medo.runtimeagentoperations.profileagentdataset.*
import tech.medo.runtimeagentoperations.reprofileagentdataset.*
import tech.medo.runtimeagentoperations.retrydatasetcontractvalidation.*
import tech.medo.runtimeagentoperations.revalidateagentdatasetaccess.*
import tech.medo.runtimeagentoperations.runtimedatasetbindingcatalog.RuntimeDatasetBindingCatalogReadModelRepository
import tech.medo.runtimeagentoperations.validateagentdatasetaccess.*
import tech.medo.runtimeagentoperations.validatedatasetcontract.*

@Component
class DatasetRetryAdapter(
    private val bindings: RuntimeDatasetBindingCatalogReadModelRepository,
    private val datasets: DatasetCapabilityReadModelRepository,
    private val access: ValidateAgentDatasetAccessService,
    private val profile: ProfileAgentDatasetService,
    private val contract: ValidateDatasetContractService,
) : RevalidateAgentDatasetAccessService, ReprofileAgentDatasetService, RetryDatasetContractValidationService {
    override fun execute(input: RevalidateAgentDatasetAccessInput): RevalidateAgentDatasetAccessResult {
        val binding = bindings.findById(input.runtimeDatasetBindingId)
        if (binding?.datasetId == null || binding.organizationId == null || binding.featureSchemaId == null ||
            binding.runtimeId == null || binding.datasetName == null || binding.filePath == null || binding.dataFormat == null
        ) return RevalidateAgentDatasetAccessResult.Unavailable("Missing or incomplete binding ${input.runtimeDatasetBindingId}.")

        val request = ValidateAgentDatasetAccessInput(
            input.datasetAccessValidationId, input.runtimeDatasetBindingId, binding.datasetId, binding.organizationId,
            binding.organizationName, binding.featureSchemaId, binding.featureDomain, binding.featureSchemaVersion,
            binding.datasetName, binding.runtimeId, binding.runtimeName, binding.filePath, binding.dataFormat,
        )
        return when (val result = access.execute(request)) {
            is ValidateAgentDatasetAccessResult.Succeeded -> RevalidateAgentDatasetAccessResult.Succeeded(
                result.readable, result.schemaReadable, result.sampleBatchReadable,
            )
            is ValidateAgentDatasetAccessResult.Rejected -> RevalidateAgentDatasetAccessResult.Rejected(result.failureReason)
            is ValidateAgentDatasetAccessResult.Unavailable -> RevalidateAgentDatasetAccessResult.Unavailable(result.failureReason)
        }
    }

    override fun execute(input: ReprofileAgentDatasetInput): ReprofileAgentDatasetResult {
        val binding = bindings.findById(input.runtimeDatasetBindingId)
        if (binding?.datasetId == null || binding.organizationId == null || binding.featureSchemaId == null ||
            binding.runtimeId == null || binding.datasetName == null
        ) return ReprofileAgentDatasetResult.Unavailable("Missing or incomplete binding ${input.runtimeDatasetBindingId}.")

        val request = ProfileAgentDatasetInput(
            input.metadataReportId, input.runtimeDatasetBindingId, binding.datasetId, binding.organizationId,
            binding.organizationName, binding.featureSchemaId, binding.featureDomain, binding.featureSchemaVersion,
            binding.datasetName, binding.runtimeId, binding.runtimeName,
        )
        return when (val result = profile.execute(request)) {
            is ProfileAgentDatasetResult.Succeeded -> ReprofileAgentDatasetResult.Succeeded(
                result.sampleCount, result.featureCount, result.schemaCompatible, result.labelCompatible,
                result.missingValueRate, result.duplicateRate, result.qualityScore, result.nonIidScore, result.classBalanceScore,
            )
            is ProfileAgentDatasetResult.Rejected -> ReprofileAgentDatasetResult.Rejected(result.failureReason)
            is ProfileAgentDatasetResult.Unavailable -> ReprofileAgentDatasetResult.Unavailable(result.failureReason)
        }
    }

    override fun execute(input: RetryDatasetContractValidationInput): RetryDatasetContractValidationResult {
        val dataset = datasets.findById(input.datasetId)
        if (dataset?.metadataReportId == null || dataset.featureSchemaId == null) {
            return RetryDatasetContractValidationResult.Unavailable("Missing profile or schema for dataset ${input.datasetId}.")
        }
        val request = ValidateDatasetContractInput(input.datasetId, dataset.metadataReportId, dataset.featureSchemaId)
        return when (val result = contract.execute(request)) {
            is ValidateDatasetContractResult.Succeeded -> RetryDatasetContractValidationResult.Succeeded(
                result.schemaCompatible, result.labelCompatible, result.qualityScore, result.nonIidScore,
            )
            is ValidateDatasetContractResult.Rejected -> RetryDatasetContractValidationResult.Rejected(
                result.schemaCompatible, result.labelCompatible, result.qualityScore, result.nonIidScore, result.failureReason,
            )
            is ValidateDatasetContractResult.Unavailable -> RetryDatasetContractValidationResult.Unavailable(result.failureReason)
        }
    }
}
