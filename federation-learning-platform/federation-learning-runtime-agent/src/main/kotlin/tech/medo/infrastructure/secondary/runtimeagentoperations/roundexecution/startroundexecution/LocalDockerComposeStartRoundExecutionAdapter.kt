package tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.startroundexecution

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.forExecutionPlan
import tech.medo.runtimeagentoperations.runtimedatasetbindingcatalog.RuntimeDatasetBindingCatalogReadModel
import tech.medo.runtimeagentoperations.runtimedatasetbindingcatalog.RuntimeDatasetBindingCatalogReadModelRepository
import tech.medo.runtimeagentoperations.startroundexecution.StartRoundExecutionInput
import tech.medo.runtimeagentoperations.startroundexecution.StartRoundExecutionResult

import java.nio.file.Path
import java.time.Duration
import java.time.Instant

@Component
class LocalDockerComposeStartRoundExecutionAdapter(
    private val approval: tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.DatasetApproval,
    private val properties: LocalRuntimeEngineProperties,
    private val commandRunner: LocalRuntimeEngineCommandRunner,
    private val runtimeEngineClient: RuntimeEngineClient,
    private val bindingRepository: RuntimeDatasetBindingCatalogReadModelRepository,
    private val trainingParameters: PlatformTrainingParametersClient
) : RoundStarter {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun supports(input: StartRoundExecutionInput): Boolean =
        properties.enabled && (properties.usesDockerCompose() || properties.usesPrestartedEngine())

    override fun start(input: StartRoundExecutionInput, jobId: String): StartRoundExecutionResult {
        if (!approval.granted(input.organizationId, input.datasetId)) {
            return StartRoundExecutionResult.Rejected(null, "Dataset ${input.datasetId} is not approved for training.")
        }
        input.personalizationParameters()
        val binding = findBinding(input)
            ?: return StartRoundExecutionResult.Rejected(
                runtimeEngineJobId = null,
                failureReason = "No runtime dataset binding uniquely matches dataset ${input.datasetId} for runtime ${input.runtimeId}."
            )
        val datasetPath = binding.filePath?.takeIf { it.isNotBlank() }
            ?: return StartRoundExecutionResult.Rejected(
                runtimeEngineJobId = null,
                failureReason = "Runtime dataset binding ${binding.runtimeDatasetBindingId} does not provide a filePath."
            )
        val runtimeEngineJobId = jobId
        val modelPlugin = input.baseModelPlugin.takeIf { it.isNotBlank() }
            ?: return StartRoundExecutionResult.Rejected(
                runtimeEngineJobId = runtimeEngineJobId,
                failureReason = "Execution plan ${input.executionPlanId} does not provide a runtime engine model plugin.",
            )

        if (properties.usesPrestartedEngine()) {
            val requestedImage = runCatching {
                runtimeEngineImageReference(input.runtimeEngineImage, input.runtimeEngineImageDigest)
            }.getOrElse {
                return StartRoundExecutionResult.Unavailable(failureReason = it.message ?: "Invalid runtime engine image.")
            }
            if (requestedImage != properties.prestartedImage) {
                return StartRoundExecutionResult.Unavailable(
                    failureReason = "Execution plan image $requestedImage does not match the configured prestarted engine image."
                )
            }
        } else {
            val compose = commandRunner.run(properties, listOf("up", "-d", properties.serviceName))
            if (!compose.succeeded) {
                return StartRoundExecutionResult.Unavailable(
                    failureReason = if (compose.timedOut) {
                        "Runtime engine docker compose up timed out after ${properties.commandTimeout}."
                    } else {
                        "Runtime engine docker compose up failed with exitCode=${compose.exitCode}: ${compose.output}"
                    }
                )
            }
        }

        val endpoint = properties.endpoint.trim().removeSuffix("/")
        try {
            waitUntilHealthy(endpoint)
        } catch (ex: Exception) {
            return StartRoundExecutionResult.Unavailable(
                failureReason = "Runtime engine health check failed: ${ex.message ?: ex.javaClass.name}"
            )
        }

        val response = try {
            val parameters = trainingParameters.get(input.trainingRunConfigurationId)
            val request = buildJobRequest(input, runtimeEngineJobId, modelPlugin, datasetPath, parameters)
            log.info("Submitting runtime engine job. endpoint={}, request={}", endpoint, request)
            runtimeEngineClient.startJob(endpoint, request)
        } catch (ex: Exception) {
            return StartRoundExecutionResult.Unavailable(
                failureReason = "Runtime engine job submission failed: ${ex.message ?: ex.javaClass.name}"
            )
        }
        if (response.status.equals("failed", ignoreCase = true)) {
            return StartRoundExecutionResult.Rejected(
                runtimeEngineJobId = runtimeEngineJobId,
                failureReason = "Runtime engine rejected job $runtimeEngineJobId: ${response.output}"
            )
        }

        log.info(
            "Started local runtime engine round execution. roundExecutionId={}, executionPlanId={}, runtimeEngineJobId={}, endpoint={}, status={}, output={}",
            input.roundExecutionId,
            input.executionPlanId,
            runtimeEngineJobId,
            endpoint,
            response.status,
            response.output
        )
        return StartRoundExecutionResult.Succeeded(runtimeEngineJobId = runtimeEngineJobId)
    }

    private fun findBinding(input: StartRoundExecutionInput): RuntimeDatasetBindingCatalogReadModel? =
        bindingRepository.forExecutionPlan(input.runtimeId, input.organizationId, input.featureSchemaId, input.datasetId)

    private fun waitUntilHealthy(endpoint: String) {
        val deadline = Instant.now().plus(properties.healthTimeout.coerceAtLeast(Duration.ofSeconds(1)))
        var lastFailure: Exception? = null
        while (Instant.now().isBefore(deadline)) {
            try {
                val health = runtimeEngineClient.health(endpoint)
                if (health.status.equals("ok", ignoreCase = true)) {
                    return
                }
            } catch (ex: Exception) {
                lastFailure = ex
            }
            Thread.sleep(properties.healthPollInterval.coerceAtLeast(Duration.ofMillis(100)).toMillis())
        }
        throw IllegalStateException(
            "Runtime engine at $endpoint did not become healthy within ${properties.healthTimeout}." +
                (lastFailure?.message?.let { " Last error: $it" } ?: "")
        )
    }

    private fun buildJobRequest(
        input: StartRoundExecutionInput,
        runtimeEngineJobId: String,
        modelPlugin: String,
        datasetPath: String,
        parameters: ExecutionTrainingParameters
    ): RuntimeEngineJobRequest {
        val localUpdatePath = "${properties.runtimeRoot}/$runtimeEngineJobId/${properties.nodeName}/local_update.json"
        val metricsPath = "${properties.runtimeRoot}/$runtimeEngineJobId/${properties.nodeName}/metrics.json"
        val weightArtifactPath = "${properties.runtimeRoot}/$runtimeEngineJobId/${properties.nodeName}/model_state_dict.pt"
        val modelArtifactPath = "${properties.runtimeRoot}/$runtimeEngineJobId/${properties.nodeName}/model.pt"
        val containerDatasetPath = toContainerDatasetPath(datasetPath)
        val globalModelPath = input.baseModelArtifactUri

        val runtimeInput = mutableMapOf<String, Any?>(
            "dataset" to datasetInput(datasetPath, containerDatasetPath)
        )
        if (globalModelPath.isNotBlank() && !globalModelPath.startsWith("builtin://")) {
            runtimeInput["globalModel"] = properties.modelLocation(globalModelPath)
        }
        input.personalizedBaseModelArtifactUri?.takeIf { it.isNotBlank() }
            ?.let { runtimeInput["personalizedBaseModel"] = properties.modelLocation(it) }

        return RuntimeEngineJobRequest(
            jobId = runtimeEngineJobId,
            roundId = input.roundNumber,
            nodeName = properties.nodeName,
            role = "trainer",
            operation = "train",
            input = runtimeInput,
            output = mapOf(
                "localUpdate" to localUpdatePath,
                "metrics" to metricsPath,
                "weightArtifact" to weightArtifactPath,
                "modelArtifact" to modelArtifactPath,
            ) + personalizedOutputs("${properties.runtimeRoot}/$runtimeEngineJobId/${properties.nodeName}") + input.ciphertextOutput(localUpdatePath.substringBeforeLast('/')),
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

    private fun datasetInput(hostDatasetPath: String, containerDatasetPath: String): Map<String, Any> {
        val base = Path.of(hostDatasetPath)
        val dataset = mutableMapOf<String, Any>(
            "path" to containerDatasetPath,
            "labelColumn" to properties.labelColumn,
            "id" to properties.idColumn
        )
        if (base.resolve("train").toFile().isDirectory) {
            dataset["train"] = "${containerDatasetPath.trimEnd('/')}/train"
        }
        if (base.resolve("val").toFile().isDirectory) {
            dataset["val"] = "${containerDatasetPath.trimEnd('/')}/val"
        }
        return dataset
    }

    private fun toContainerDatasetPath(datasetPath: String): String {
        val hostRoot = properties.datasetHostRoot.takeIf { it.isNotBlank() } ?: return datasetPath
        val containerRoot = properties.datasetContainerRoot.takeIf { it.isNotBlank() } ?: return datasetPath
        val normalizedDatasetPath = Path.of(datasetPath).toAbsolutePath().normalize().toString()
        val normalizedHostRoot = Path.of(hostRoot).toAbsolutePath().normalize().toString()
        return if (normalizedDatasetPath == normalizedHostRoot || normalizedDatasetPath.startsWith("$normalizedHostRoot/")) {
            containerRoot.trimEnd('/') + normalizedDatasetPath.removePrefix(normalizedHostRoot)
        } else {
            datasetPath
        }
    }


}
