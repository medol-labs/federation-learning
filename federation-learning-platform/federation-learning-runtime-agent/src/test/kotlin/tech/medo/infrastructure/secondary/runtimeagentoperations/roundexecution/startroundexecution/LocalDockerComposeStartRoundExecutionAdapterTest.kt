package tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.startroundexecution

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.mockito.Mockito
import tech.medo.runtimeagentoperations.retryroundexecutionafterstartfailure.*
import tech.medo.runtimeagentoperations.retryroundexecutionafterruntimefailure.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.Pageable
import tech.medo.runtimeagentoperations.runtimedatasetbindingcatalog.RuntimeDatasetBindingCatalogReadModel
import tech.medo.runtimeagentoperations.runtimedatasetbindingcatalog.RuntimeDatasetBindingCatalogReadModelCriteria
import tech.medo.runtimeagentoperations.runtimedatasetbindingcatalog.RuntimeDatasetBindingCatalogReadModelProjection
import tech.medo.runtimeagentoperations.runtimedatasetbindingcatalog.RuntimeDatasetBindingCatalogReadModelRepository
import tech.medo.runtimeagentoperations.startroundexecution.StartRoundExecutionInput
import tech.medo.runtimeagentoperations.startroundexecution.StartRoundExecutionResult
import java.math.BigDecimal
import java.time.Duration
import java.time.LocalDateTime
import java.util.UUID

class LocalDockerComposeStartRoundExecutionAdapterTest {
    private val runtimeId = UUID.fromString("11111111-1111-4111-8111-111111111111")
    private val organizationId = UUID.fromString("22222222-2222-4222-8222-222222222222")

    @Test
    fun kubernetesUsesExecutionPlanImageInsteadOfAgentDefault() {
        val images = mutableListOf<String>()
        val manager = object : RuntimeEngineResourceManager {
            override fun ensureStarted(jobId: String, image: String) { images += image }
            override fun delete(jobId: String) = Unit
        }
        val client = RecordingClient()
        val plan = input()
        val adapter = KubernetesStartRoundExecutionAdapter(
            { _, _ -> true },
            LocalRuntimeEngineProperties(mode = "kubernetes", kubernetesImage = "registry.example/old-engine:v1"),
            manager, client, bindingRepository(listOf(binding(filePath = "/workspace/datasets/images"))),
            PlatformTrainingParametersClient { id ->
                assertEquals(plan.trainingRunConfigurationId, id)
                ExecutionTrainingParameters(200, 0.05, optimizer = "SGD", lossFunction = "BINARY_CROSS_ENTROPY", gradientClippingNorm = 1.5)
            }
        )
        val digest = "sha256:" + "a".repeat(64)
        val image = "registry.example/new-engine:v2@$digest"
        val result = adapter.execute(plan.copy(runtimeEngineImage = image, runtimeEngineImageDigest = digest))
        assertTrue(result is StartRoundExecutionResult.Succeeded)
        assertEquals(listOf(image), images)
        assertEquals(200, client.jobs.single().modelParameter["epoch"])
        assertEquals(0.05, client.jobs.single().modelParameter["learningRate"])
        assertEquals("SGD", client.jobs.single().modelParameter["optimizer"])
        assertEquals("BINARY_CROSS_ENTROPY", client.jobs.single().modelParameter["lossFunction"])
        assertEquals(1.5, client.jobs.single().modelParameter["gradientClippingNorm"])
    }

    @Test
    fun runtimeEngineImagePinsDigestAndRejectsConflictingSnapshots() {
        val digest = "sha256:" + "a".repeat(64)
        val image = "registry.example/engine:v2"
        assertEquals("$image@$digest", runtimeEngineImageReference(image, digest))
        assertEquals(image, runtimeEngineImageReference(image, null))
        assertThrows(IllegalArgumentException::class.java) { runtimeEngineImageReference("$image@$digest", "sha256:" + "b".repeat(64)) }
        assertThrows(IllegalArgumentException::class.java) { runtimeEngineImageReference(image, "invalid") }
        assertThrows(IllegalArgumentException::class.java) { runtimeEngineImageReference("", null) }
    }

    @Test
    fun prestartedEngineUsesConfiguredEndpointWithoutInvokingDocker() {
        val runner = RecordingRunner(LocalRuntimeEngineCommandResult(exitCode = 1, output = "must not run", timedOut = false))
        val client = RecordingClient()
        val image = "registry.example/engine:v1"
        val adapter = LocalDockerComposeStartRoundExecutionAdapter(
            { _, _ -> true },
            LocalRuntimeEngineProperties(mode = "prestarted", endpoint = "http://training-engine:8080", prestartedImage = image),
            runner, client, bindingRepository(listOf(binding(filePath = "/workspace/datasets/alice.csv"))),
            PlatformTrainingParametersClient { ExecutionTrainingParameters(1, .001) }
        )
        val plan = input().copy(runtimeEngineImage = image, runtimeEngineImageDigest = null)
        assertTrue(adapter.supports(plan))
        assertTrue(adapter.execute(plan.copy(runtimeEngineImage = "registry.example/other:v1")) is StartRoundExecutionResult.Unavailable)
        assertTrue(client.healthEndpoints.isEmpty())
        assertTrue(adapter.execute(plan) is StartRoundExecutionResult.Succeeded)
        assertTrue(runner.commands.isEmpty())
        assertEquals(listOf("http://training-engine:8080"), client.healthEndpoints)
        assertEquals(1, client.jobs.size)
    }

    @Test
    fun submitsThePlannedDatasetEvenWhenTheSameRuntimeHasANewerCompatibleBinding() {
        val runner = RecordingRunner(LocalRuntimeEngineCommandResult(exitCode = 0, output = "started", timedOut = false))
        val client = RecordingClient()
        val adapter = adapter(
            runner = runner,
            client = client,
            bindings = listOf(
                binding(filePath = "../volumes/datasets/alice.csv"),
                binding(filePath = "../volumes/datasets/other.csv").copy(
                    datasetId = UUID.randomUUID(), runtimeDatasetBindingId = UUID.randomUUID(),
                    configuredAt = LocalDateTime.now().plusDays(1)
                )
            )
        )

        val result = adapter.execute(input())

        assertTrue(result is StartRoundExecutionResult.Succeeded)
        assertEquals("round-1-55555555-5555-4555-8555-555555555555", (result as StartRoundExecutionResult.Succeeded).runtimeEngineJobId)
        assertEquals(listOf(listOf("up", "-d", "runtime-engine")), runner.commands)
        assertEquals("http://localhost:18080", client.healthEndpoints.single())
        val request = client.jobs.single()
        assertEquals("round-1-55555555-5555-4555-8555-555555555555", request.jobId)
        assertEquals("train", request.operation)
        assertEquals("local-runtime", request.nodeName)
        assertEquals("/workspace/datasets/alice.csv", (request.input["dataset"] as Map<*, *>)["path"])
        assertEquals("readmission_risk", (request.input["dataset"] as Map<*, *>)["labelColumn"])
        assertEquals("/workspace/tmp/runtime-engine/round-1-55555555-5555-4555-8555-555555555555/local-runtime/local_update.json", request.output["localUpdate"])
        assertEquals("SKLEARN_LOGISTIC_REGRESSION", request.modelParameter["modelPlugin"])
        assertEquals(.001, request.modelParameter["learningRate"])
        assertEquals(32, request.modelParameter["batchSize"])
        assertEquals("paillier", request.jobParameter["encryptMethod"])
        assertEquals(input().secureAggregationSessionId, request.jobParameter["sessionId"])
        assertTrue(request.output.containsKey("encryptedUpdate"))
    }

    @Test
    fun rejectsWhenDatasetBindingIsMissing() {
        val adapter = adapter(bindings = emptyList())

        val result = adapter.execute(input())

        assertTrue(result is StartRoundExecutionResult.Rejected)
        result as StartRoundExecutionResult.Rejected
        assertTrue(result.failureReason.contains("No runtime dataset binding"))
    }

    @Test
    fun reportsUnavailableWhenDockerComposeFails() {
        val adapter = adapter(
            runner = RecordingRunner(LocalRuntimeEngineCommandResult(exitCode = 1, output = "compose failed", timedOut = false)),
            bindings = listOf(binding(filePath = "../volumes/datasets/alice.csv"))
        )

        val result = adapter.execute(input())

        assertTrue(result is StartRoundExecutionResult.Unavailable)
        result as StartRoundExecutionResult.Unavailable
        assertTrue(result.failureReason.contains("docker compose up failed"))
    }

    @Test
    fun reportsUnavailableWhenRuntimeEngineHealthCheckFails() {
        val adapter = adapter(
            client = RecordingClient(healthException = IllegalStateException("connection refused")),
            bindings = listOf(binding(filePath = "../volumes/datasets/alice.csv"))
        )

        val result = adapter.execute(input())

        assertTrue(result is StartRoundExecutionResult.Unavailable)
        result as StartRoundExecutionResult.Unavailable
        assertTrue(result.failureReason.contains("health check failed"))
    }

    @Test
    fun reportsUnavailableWhenRuntimeEngineJobSubmissionFails() {
        val adapter = adapter(
            client = RecordingClient(startException = IllegalStateException("boom")),
            bindings = listOf(binding(filePath = "../volumes/datasets/alice.csv"))
        )

        val result = adapter.execute(input())

        assertTrue(result is StartRoundExecutionResult.Unavailable)
        result as StartRoundExecutionResult.Unavailable
        assertTrue(result.failureReason.contains("job submission failed"))
    }

    @Test
    fun retriesRestoreThePlanAndUseSeparateJobIds() {
        val plan = input()
        val mapper = jacksonObjectMapper()
        val plans = Mockito.mock(AcceptedRoundPlans::class.java)
        Mockito.`when`(plans.findById(plan.executionPlanId)).thenReturn(
            java.util.Optional.of(AcceptedRoundPlan(plan.executionPlanId, mapper.writeValueAsString(plan))),
        )
        val client = RecordingClient()
        val starter = adapter(client = client, bindings = listOf(binding("../volumes/datasets/alice.csv")))
        val retry = RoundRetryAdapter(plans, listOf(starter), mapper)
        with(plan) {
            val first = RetryRoundExecutionAfterStartFailureInput(
                roundExecutionId, executionSessionId, executionPlanId, trainingJobId, trainingRunConfigurationId,
                roundId, roundNumber, runtimeId, datasetId, organizationId, featureSchemaId, baseModelId, "restart",
            )
            assertTrue(retry.execute(first.copy(runtimeId = UUID.randomUUID())) is RetryRoundExecutionAfterStartFailureResult.Rejected)
            assertTrue(retry.execute(first) is RetryRoundExecutionAfterStartFailureResult.Succeeded)
            val second = RetryRoundExecutionAfterRuntimeFailureInput(
                roundExecutionId, executionSessionId, executionPlanId, trainingJobId, trainingRunConfigurationId,
                roundId, roundNumber, runtimeId, datasetId, organizationId, featureSchemaId, baseModelId, "retry",
            )
            assertTrue(retry.execute(second) is RetryRoundExecutionAfterRuntimeFailureResult.Succeeded)
            assertEquals(2, client.jobs.size)
            assertEquals(2, client.jobs.map { it.jobId }.distinct().size)
            assertTrue(client.jobs.all { it.jobParameter["sessionId"] == secureAggregationSessionId })
        }
    }

    private fun adapter(
        runner: RecordingRunner = RecordingRunner(LocalRuntimeEngineCommandResult(exitCode = 0, output = "started", timedOut = false)),
        client: RecordingClient = RecordingClient(),
        bindings: List<RuntimeDatasetBindingCatalogReadModel>
    ): LocalDockerComposeStartRoundExecutionAdapter =
        LocalDockerComposeStartRoundExecutionAdapter(
            { _, _ -> true },
            properties = LocalRuntimeEngineProperties(
                composeFile = "../federation-learning-runtime-engine/docker-compose.yml",
                projectName = "runtime-engine",
                serviceName = "runtime-engine",
                endpoint = "http://localhost:18080",
                nodeName = "local-runtime",
                datasetHostRoot = "../volumes/datasets",
                datasetContainerRoot = "/workspace/datasets",
                healthTimeout = Duration.ofMillis(250),
                healthPollInterval = Duration.ofMillis(10)
            ),
            commandRunner = runner,
            runtimeEngineClient = client,
            bindingRepository = bindingRepository(bindings),
            trainingParameters = PlatformTrainingParametersClient { ExecutionTrainingParameters(1, .001) }
        )

    private fun input(): StartRoundExecutionInput =
        StartRoundExecutionInput(
            datasetId = UUID.fromString("cccccccc-cccc-4ccc-8ccc-cccccccccccc"),
            roundExecutionId = UUID.fromString("33333333-3333-4333-8333-333333333333"),
            executionSessionId = UUID.fromString("44444444-4444-4444-8444-444444444444"),
            executionPlanId = UUID.fromString("55555555-5555-4555-8555-555555555555"),
            trainingJobId = UUID.fromString("66666666-6666-4666-8666-666666666666"),
            trainingRunConfigurationId = UUID.fromString("77777777-7777-4777-8777-777777777777"),
            roundId = UUID.fromString("88888888-8888-4888-8888-888888888888"),
            roundNumber = 1,
            runtimeId = runtimeId,
            organizationId = organizationId,
            featureSchemaId = UUID.fromString("99999999-9999-4999-8999-999999999999"),
            personalizationMode = "GLOBAL_ONLY",
            personalizationScope = "FEDERATION",
            personalizedArtifactPolicy = "NONE",
            personalizationMetric = null,
            minimumPersonalizationLift = BigDecimal.ZERO,
            personalizationTargetType = null,
            personalizationTargetId = null,
            personalizationCohortId = null,
            personalizationProfileId = null,
            baseModelId = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"),
            baseModelArtifactUri = "file:///workspace/inputs/global_model.json",
            baseModelRegistryRef = "local",
            modelInputConfig = null,
            baseModelPlugin = "SKLEARN_LOGISTIC_REGRESSION",
            baseModelFormat = "json",
            baseModelArtifactDigest = "sha256:abc",
            baseModelSignatureUri = null,
            personalizedBaseModelId = null,
            personalizedBaseModelArtifactUri = null,
            personalizedBaseModelArtifactDigest = null,
            runtimeEngineProfileId = UUID.fromString("eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee"),
            runtimeEngineProfileName = "Python Linear Runtime",
            runtimeEnginePluginProfile = "python-linear",
            runtimeEngineImage = "registry.example.com/runtime-engine:python-linear",
            runtimeEngineImageDigest = "sha256:runtime-engine",
            secureAggregationRequired = true,
            secureAggregationSessionId = UUID.fromString("dddddddd-dddd-4ddd-8ddd-dddddddddddd"),
            encryptionScheme = "PAILLIER",
            publicKeyVersion = "local-dev-v1",
            publicKeyRef = "local://secure-aggregation/public-keys/local-dev-v1",
            encryptedParameterScale = 1000000
        )

    private fun binding(filePath: String): RuntimeDatasetBindingCatalogReadModel =
        RuntimeDatasetBindingCatalogReadModel(
            runtimeDatasetBindingId = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb"),
            datasetId = UUID.fromString("cccccccc-cccc-4ccc-8ccc-cccccccccccc"),
            organizationId = organizationId,
            runtimeId = runtimeId,
            organizationName = "Test Organization",
            featureSchemaId = UUID.fromString("99999999-9999-4999-8999-999999999999"),
            featureDomain = "credit-risk",
            featureSchemaVersion = "v1",
            datasetName = "alice",
            runtimeName = "local runtime",
            filePath = filePath,
            dataFormat = "CSV",
            configuredAt = LocalDateTime.now(),
            userId = null,
            sessionId = null,
            correlationId = null,
            causationId = null,
            traceId = null,
            tenantId = null
        )

    private fun bindingRepository(
        bindings: List<RuntimeDatasetBindingCatalogReadModel>
    ): RuntimeDatasetBindingCatalogReadModelRepository =
        object : RuntimeDatasetBindingCatalogReadModelRepository {
            override fun findAll(pageable: Pageable): Page<RuntimeDatasetBindingCatalogReadModel> =
                PageImpl(bindings)

            override fun findAllByCriteria(
                criteria: RuntimeDatasetBindingCatalogReadModelCriteria?,
                pageable: Pageable
            ): Page<RuntimeDatasetBindingCatalogReadModel> =
                PageImpl(bindings.filter {
                    it.datasetId.toString() == criteria?.datasetId?.equals &&
                        it.featureSchemaId.toString() == criteria?.featureSchemaId?.equals &&
                        it.organizationId.toString() == criteria?.organizationId?.equals &&
                        it.runtimeId.toString() == criteria?.runtimeId?.equals
                })

            override fun findById(id: UUID): RuntimeDatasetBindingCatalogReadModel? = null
            override fun findByIdWithAccessPolicy(id: UUID): RuntimeDatasetBindingCatalogReadModel? = findById(id)
            override fun findProjectionById(id: UUID): RuntimeDatasetBindingCatalogReadModelProjection? = null
            override fun save(projection: RuntimeDatasetBindingCatalogReadModelProjection) = Unit
        }

    private class RecordingRunner(
        private val result: LocalRuntimeEngineCommandResult
    ) : LocalRuntimeEngineCommandRunner {
        val commands = mutableListOf<List<String>>()

        override fun run(properties: LocalRuntimeEngineProperties, arguments: List<String>): LocalRuntimeEngineCommandResult {
            commands += arguments
            return result
        }
    }

    private class RecordingClient(
        private val healthException: RuntimeException? = null,
        private val startException: RuntimeException? = null
    ) : RuntimeEngineClient {
        val healthEndpoints = mutableListOf<String>()
        val jobs = mutableListOf<RuntimeEngineJobRequest>()

        override fun health(endpoint: String): RuntimeEngineHealthResponse {
            healthException?.let { throw it }
            healthEndpoints += endpoint
            return RuntimeEngineHealthResponse(status = "ok", nodeName = "Alice")
        }

        override fun startJob(endpoint: String, request: RuntimeEngineJobRequest): RuntimeEngineJobResponse {
            startException?.let { throw it }
            jobs += request
            return RuntimeEngineJobResponse(jobId = request.jobId, nodeName = request.nodeName, status = "running")
        }

        override fun getJob(endpoint: String, jobId: String): RuntimeEngineJobResponse =
            RuntimeEngineJobResponse(jobId = jobId, nodeName = "local-runtime", status = "running")

        override fun cancelJob(endpoint: String, jobId: String): RuntimeEngineJobResponse =
            RuntimeEngineJobResponse(jobId = jobId, nodeName = "local-runtime", status = "cancelled")
    }
}
