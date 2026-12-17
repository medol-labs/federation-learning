package tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.startroundexecution

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.forExecutionPlan
import tech.medo.runtimeagentoperations.runtimedatasetbindingcatalog.RuntimeDatasetBindingCatalogReadModelRepository
import tech.medo.runtimeagentoperations.startroundexecution.StartRoundExecutionInput
import tech.medo.runtimeagentoperations.startroundexecution.StartRoundExecutionResult

import java.nio.file.Path
import java.time.Duration
import java.time.Instant

@Component
class KubernetesStartRoundExecutionAdapter(
    private val approval: tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.DatasetApproval,
    private val properties: LocalRuntimeEngineProperties,
    private val manager: RuntimeEngineResourceManager,
    private val runtimeEngineClient: RuntimeEngineClient,
    private val bindingRepository: RuntimeDatasetBindingCatalogReadModelRepository,
    private val trainingParameters: PlatformTrainingParametersClient
) : RoundStarter {
    override fun supports(input: StartRoundExecutionInput): Boolean = properties.enabled && properties.usesKubernetes()

    override fun start(input: StartRoundExecutionInput, jobId: String): StartRoundExecutionResult {
        if (!approval.granted(input.organizationId, input.datasetId)) {
            return StartRoundExecutionResult.Rejected(null, "Dataset ${input.datasetId} is not approved for training.")
        }
        val binding = bindingRepository.forExecutionPlan(input.runtimeId, input.organizationId, input.featureSchemaId, input.datasetId)
            ?: return StartRoundExecutionResult.Rejected(null, "No unique binding for planned dataset ${input.datasetId} on runtime ${input.runtimeId}.")
        val datasetPath = binding.filePath?.takeIf(String::isNotBlank)
            ?: return StartRoundExecutionResult.Rejected(
                null,
                "Runtime dataset binding ${binding.runtimeDatasetBindingId} does not provide a filePath."
            )
        val modelPlugin = input.baseModelPlugin.takeIf(String::isNotBlank)
            ?: return StartRoundExecutionResult.Rejected(
                null,
                "Execution plan ${input.executionPlanId} does not provide a runtime engine model plugin."
            )

        return try {
            input.personalizationParameters()
            val parameters = trainingParameters.get(input.trainingRunConfigurationId)
            manager.ensureStarted(jobId, runtimeEngineImageReference(input.runtimeEngineImage, input.runtimeEngineImageDigest))
            val endpoint = properties.endpointFor(jobId)
            waitUntilHealthy(endpoint)
            val request = jobRequest(input, jobId, modelPlugin, datasetPath, parameters)
            val response = runtimeEngineClient.startJob(endpoint, request)
            if (response.status.equals("failed", ignoreCase = true)) {
                manager.delete(jobId)
                StartRoundExecutionResult.Rejected(jobId, "Runtime engine rejected job $jobId: ${response.output}")
            } else {
                log.info("Started Kubernetes runtime engine job. jobId={}, endpoint={}, status={}", jobId, endpoint, response.status)
                StartRoundExecutionResult.Succeeded(jobId)
            }
        } catch (ex: Exception) {
            runCatching { manager.delete(jobId) }
            StartRoundExecutionResult.Unavailable("Kubernetes runtime engine startup failed: ${ex.message ?: ex.javaClass.name}")
        }
    }

    private fun waitUntilHealthy(endpoint: String) {
        val deadline = Instant.now().plus(properties.healthTimeout.coerceAtLeast(Duration.ofSeconds(1)))
        var lastFailure: Exception? = null
        while (Instant.now().isBefore(deadline)) {
            try {
                if (runtimeEngineClient.health(endpoint).status.equals("ok", ignoreCase = true)) return
            } catch (ex: Exception) {
                lastFailure = ex
            }
            Thread.sleep(properties.healthPollInterval.coerceAtLeast(Duration.ofMillis(200)).toMillis())
        }
        throw IllegalStateException(
            "Runtime engine at $endpoint did not become healthy within ${properties.healthTimeout}." +
                (lastFailure?.message?.let { " Last error: $it" } ?: "")
        )
    }

    private fun jobRequest(
        input: StartRoundExecutionInput,
        jobId: String,
        modelPlugin: String,
        datasetPath: String,
        parameters: ExecutionTrainingParameters
    ): RuntimeEngineJobRequest {
        val outputRoot = "${properties.runtimeRoot}/$jobId/${properties.nodeName}"
        return RuntimeEngineJobRequest(
            jobId = jobId,
            roundId = input.roundNumber,
            nodeName = properties.nodeName,
            role = "trainer",
            operation = "train",
            input = buildMap {
                put("dataset", datasetInput(datasetPath))
                if (!input.baseModelArtifactUri.startsWith("builtin://")) put("globalModel", properties.modelLocation(input.baseModelArtifactUri))
                input.personalizedBaseModelArtifactUri?.takeIf { it.isNotBlank() }
                    ?.let { put("personalizedBaseModel", properties.modelLocation(it)) }
            },
            output = mapOf(
                "localUpdate" to "$outputRoot/local_update.json",
                "metrics" to "$outputRoot/metrics.json",
                "weightArtifact" to "$outputRoot/model_state_dict.pt",
                "modelArtifact" to "$outputRoot/model.pt"
            ) + personalizedOutputs(outputRoot) + input.ciphertextOutput(outputRoot),
            modelParameter = mapOf(
                "modelPlugin" to modelPlugin,
                "initialSeed" to (input.baseModelId.hashCode() and Int.MAX_VALUE),
                "baseModelArtifactDigest" to input.baseModelArtifactDigest.takeIf {
                    input.baseModelArtifactUri.startsWith("file://") && !input.baseModelArtifactUri.startsWith("file:///")
                },
                "engine" to "python",
                "process" to "train",
            ) + parameters.engineParameters() + input.personalizationParameters() + input.modelInputConfig?.let {
                mapOf("modelInputConfig" to com.fasterxml.jackson.databind.ObjectMapper().readTree(it))
            }.orEmpty(),
            jobParameter = input.protectionParameters(),
            runtimeRoot = properties.runtimeRoot
        )
    }

    private fun datasetInput(datasetPath: String): Map<String, Any> {
        val base = Path.of(datasetPath)
        val dataset = mutableMapOf<String, Any>(
            "path" to datasetPath,
            "labelColumn" to properties.labelColumn,
            "id" to properties.idColumn
        )
        if (base.resolve("train").toFile().isDirectory) {
            dataset["train"] = "$datasetPath/train"
        }
        if (base.resolve("val").toFile().isDirectory) {
            dataset["val"] = "$datasetPath/val"
        }
        return dataset
    }

    companion object {
        private val log = LoggerFactory.getLogger(KubernetesStartRoundExecutionAdapter::class.java)
    }
}
