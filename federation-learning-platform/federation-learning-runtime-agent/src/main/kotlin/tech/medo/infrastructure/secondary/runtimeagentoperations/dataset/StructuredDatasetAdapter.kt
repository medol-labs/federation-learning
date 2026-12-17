package tech.medo.infrastructure.secondary.runtimeagentoperations.dataset

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import tech.medo.runtimeagentoperations.datasetcapability.DatasetCapabilityReadModelRepository
import tech.medo.runtimeagentoperations.profileagentdataset.*
import tech.medo.runtimeagentoperations.validateagentdatasetaccess.*
import tech.medo.runtimeagentoperations.validatedatasetcontract.*
import java.math.BigDecimal

@Component
class StructuredDatasetAdapter(
    private val bindings: RuntimeDatasetBindingLookup,
    private val datasets: DatasetCapabilityReadModelRepository,
    @Value("\${runtime-agent.local-runtime-engine.dataset-host-root:../../volumes/datasets}")
    private val hostRoot: String = "../../volumes/datasets",
    @Value("\${runtime-agent.local-runtime-engine.dataset-container-root:/workspace/datasets}")
    private val containerRoot: String = "/workspace/datasets",
) : ValidateAgentDatasetAccessService, ProfileAgentDatasetService, ValidateDatasetContractService {
    private val formats = RuntimeDatasetFormat.structured

    override fun supports(input: ValidateAgentDatasetAccessInput) = formats.any { it.matches(input.dataFormat) }

    override fun supports(input: ProfileAgentDatasetInput) =
        bindings.resolve(input.datasetId, formats, input.runtimeDatasetBindingId) != null

    override fun supports(input: ValidateDatasetContractInput) =
        bindings.resolve(input.datasetId, formats, null) != null

    override fun execute(input: ValidateAgentDatasetAccessInput): ValidateAgentDatasetAccessResult {
        val format = formats.firstOrNull { it.matches(input.dataFormat) }
            ?: return ValidateAgentDatasetAccessResult.Rejected("Unsupported dataset format: ${input.dataFormat}")
        inspect(RuntimeDatasetBindingMatch(input.filePath, format)).getOrElse {
            return ValidateAgentDatasetAccessResult.Rejected(it.message ?: "Unreadable dataset")
        }
        return ValidateAgentDatasetAccessResult.Succeeded(true, true, true)
    }

    override fun execute(input: ProfileAgentDatasetInput): ProfileAgentDatasetResult {
        val binding = bindings.resolve(input.datasetId, formats, input.runtimeDatasetBindingId)
        val profile = inspect(binding).getOrElse {
            return ProfileAgentDatasetResult.Rejected(it.message ?: "Cannot profile dataset")
        }
        val schema = datasets.findById(input.datasetId)
            ?: return ProfileAgentDatasetResult.Rejected("Dataset schema snapshot unavailable")
        if (schema.featureSchemaId != input.featureSchemaId) return ProfileAgentDatasetResult.Rejected("Feature schema mismatch")
        val (features, labels) = profile.compatible(schema)
        return ProfileAgentDatasetResult.Succeeded(
            sampleCount = profile.samples, featureCount = profile.width,
            schemaCompatible = features, labelCompatible = labels,
            missingValueRate = BigDecimal.ZERO, duplicateRate = null,
            qualityScore = if (features && labels) BigDecimal.ONE else BigDecimal.ZERO,
            nonIidScore = null, classBalanceScore = null,
        )
    }

    override fun execute(input: ValidateDatasetContractInput): ValidateDatasetContractResult {
        fun reject(reason: String, features: Boolean = false, labels: Boolean = false) =
            ValidateDatasetContractResult.Rejected(features, labels, BigDecimal.ZERO, BigDecimal.ZERO, reason)
        val schema = datasets.findById(input.datasetId) ?: return reject("Dataset schema snapshot unavailable")
        if (schema.featureSchemaId != input.featureSchemaId) return reject("Feature schema mismatch")
        val profile = inspect(bindings.resolve(input.datasetId, formats, null)).getOrElse {
            return reject(it.message ?: "Cannot validate dataset")
        }
        val (features, labels) = profile.compatible(schema)
        if (!features || !labels) {
            return reject("Expected features ${profile.features} and label ${profile.label} with cardinality ${profile.cardinality}",
                features, labels)
        }
        return ValidateDatasetContractResult.Succeeded(true, true, BigDecimal.ONE, BigDecimal.ZERO)
    }

    private fun StructuredProfile.compatible(schema: tech.medo.runtimeagentoperations.datasetcapability.DatasetCapabilityReadModel): Pair<Boolean, Boolean> {
        val fields = schema.features.filterNot { it.isIdentifier }
        val valid = features.all { key -> fields.any { it.featureName == key } } &&
            fields.none { it.required && it.featureName !in features }
        val declared = schema.labels.singleOrNull()
        return valid to (declared?.labelName == label && declared.cardinality == cardinality)
    }

    private fun inspect(binding: RuntimeDatasetBindingMatch?): Result<StructuredProfile> {
        if (binding == null || binding.filePath.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Dataset binding or file path missing"))
        }
        return try {
            val path = resolveRuntimeDatasetPath(binding.filePath.trim(), hostRoot, containerRoot)
            Result.success(StructuredDatasetInspector.inspect(path, binding.format))
        } catch (e: com.fasterxml.jackson.core.JsonProcessingException) {
            Result.failure(IllegalArgumentException("Invalid ${binding.format} JSON at line ${e.location?.lineNr}"))
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        } catch (e: java.io.IOException) {
            Result.failure(e)
        }
    }
}
