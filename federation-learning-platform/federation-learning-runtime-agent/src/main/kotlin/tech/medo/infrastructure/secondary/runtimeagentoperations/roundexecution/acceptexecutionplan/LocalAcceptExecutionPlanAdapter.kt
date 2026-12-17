package tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.acceptexecutionplan

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.forExecutionPlan
import tech.medo.runtimeagentoperations.acceptexecutionplan.AcceptExecutionPlanInput
import tech.medo.runtimeagentoperations.acceptexecutionplan.AcceptExecutionPlanResult
import tech.medo.runtimeagentoperations.acceptexecutionplan.AcceptExecutionPlanService
import tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.RuntimeDatasetFormat
import java.nio.file.Files
import java.nio.file.Path
import tech.medo.runtimeagentoperations.runtimedatasetbindingcatalog.RuntimeDatasetBindingCatalogReadModelRepository

@Component
class LocalAcceptExecutionPlanAdapter(
    private val approval: tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.DatasetApproval,
    private val bindingRepository: RuntimeDatasetBindingCatalogReadModelRepository,
    private val preflight: ExecutionPlanPreflight
) : AcceptExecutionPlanService {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun execute(input: AcceptExecutionPlanInput): AcceptExecutionPlanResult {
        val binding = bindingRepository.forExecutionPlan(input.runtimeId, input.organizationId, input.featureSchemaId, input.datasetId)
        val runtimeIdentityMatched = binding != null
        val runtimeDatasetBindingAvailable = binding != null
        val rejectionReasons = mutableListOf<String>()
        val approved = approval.granted(input.organizationId, input.datasetId)
        if (!approved) rejectionReasons.add("Dataset ${input.datasetId} is not approved for training.")
        if (binding == null) rejectionReasons.add("No runtime dataset binding uniquely matches dataset ${input.datasetId} for runtime ${input.runtimeId}.")
        val path = binding?.filePath?.takeIf { approved && it.isNotBlank() }?.let {
            try { preflight.datasetPath(it) } catch (_: java.nio.file.InvalidPathException) { null }
        }
        val format = RuntimeDatasetFormat.entries.firstOrNull { it.matches(binding?.dataFormat) }
        val datasetAccessValidated = path != null && Files.isReadable(path) &&
            (if (format == RuntimeDatasetFormat.IMAGE_FOLDER) Files.isDirectory(path.resolve("train")) else Files.isRegularFile(path))
        if (approved && !datasetAccessValidated) rejectionReasons.add("Runtime dataset is not readable.")
        val baseModelAvailable = artifactAvailable(input.baseModelArtifactUri) &&
            ((input.personalizedBaseModelId == null && input.personalizedBaseModelArtifactUri == null) ||
                artifactAvailable(input.personalizedBaseModelArtifactUri))
        if (!baseModelAvailable) rejectionReasons.add("Missing or unsupported model artifact reference.")
        val trainingConfigurationSupported = if (format == null || path == null || !datasetAccessValidated) {
            if (binding != null && format == null) rejectionReasons.add("Unsupported dataset format: ${binding.dataFormat}")
            false
        } else try {
            preflight.validate(input, format, path)
            true
        } catch (e: Exception) {
            val reason = when (e) {
                is feign.FeignException -> "Training configuration lookup failed (HTTP ${e.status()})"
                is com.fasterxml.jackson.core.JsonProcessingException -> "Invalid input mapping or dataset schema JSON"
                is java.io.IOException -> "Dataset or its schema file is unreadable"
                is IllegalArgumentException -> e.message ?: "Invalid training configuration"
                else -> {
                    log.warn("Execution plan preflight failed for {}", input.executionPlanId, e)
                    "Execution plan compatibility check failed"
                }
            }
            rejectionReasons.add(reason)
            false
        }
        val runtimeResourceAvailable = true
        val runtimeAgentIdle = true
        val accepted = rejectionReasons.isEmpty()
        log.info(
            "Evaluated execution plan local requirements. executionPlanId={}, runtimeId={}, accepted={}, runtimeIdentityMatched={}, runtimeDatasetBindingAvailable={}, datasetAccessValidated={}, baseModelAvailable={}, trainingConfigurationSupported={}, runtimeResourceAvailable={}, runtimeAgentIdle={}, rejectionReasons={}",
            input.executionPlanId,
            input.runtimeId,
            accepted,
            runtimeIdentityMatched,
            runtimeDatasetBindingAvailable,
            datasetAccessValidated,
            baseModelAvailable,
            trainingConfigurationSupported,
            runtimeResourceAvailable,
            runtimeAgentIdle,
            rejectionReasons
        )

        return if (accepted) {
            AcceptExecutionPlanResult.Succeeded(
                localExecutionRequirementsSatisfied = true,
                runtimeIdentityMatched = runtimeIdentityMatched,
                runtimeDatasetBindingAvailable = runtimeDatasetBindingAvailable,
                datasetAccessValidated = datasetAccessValidated,
                baseModelAvailable = baseModelAvailable,
                trainingConfigurationSupported = trainingConfigurationSupported,
                runtimeResourceAvailable = runtimeResourceAvailable,
                runtimeAgentIdle = runtimeAgentIdle
            )
        } else {
            AcceptExecutionPlanResult.Rejected(
                localExecutionRequirementsSatisfied = false,
                runtimeIdentityMatched = runtimeIdentityMatched,
                runtimeDatasetBindingAvailable = runtimeDatasetBindingAvailable,
                datasetAccessValidated = datasetAccessValidated,
                baseModelAvailable = baseModelAvailable,
                trainingConfigurationSupported = trainingConfigurationSupported,
                runtimeResourceAvailable = runtimeResourceAvailable,
                runtimeAgentIdle = runtimeAgentIdle,
                rejectionReasons = rejectionReasons
            )
        }
    }

    private fun artifactAvailable(value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        if (value.startsWith("builtin://")) return value.removePrefix("builtin://").isNotBlank()
        return try {
            val uri = java.net.URI(value)
            when (uri.scheme) {
                "http", "https" -> !uri.host.isNullOrBlank()
                "file" -> if (uri.authority != null) {
                    java.util.UUID.fromString(value.removePrefix("file://"))
                    true
                } else Files.isReadable(Path.of(uri)) && Files.isRegularFile(Path.of(uri))
                else -> false
            }
        } catch (_: IllegalArgumentException) { false }
        catch (_: java.net.URISyntaxException) { false }
    }
}
