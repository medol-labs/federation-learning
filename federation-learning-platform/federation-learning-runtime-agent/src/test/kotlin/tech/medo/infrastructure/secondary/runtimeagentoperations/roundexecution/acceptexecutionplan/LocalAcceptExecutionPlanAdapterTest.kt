package tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.acceptexecutionplan

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.Pageable
import tech.medo.runtimeagentoperations.acceptexecutionplan.AcceptExecutionPlanInput
import tech.medo.runtimeagentoperations.acceptexecutionplan.AcceptExecutionPlanResult
import tech.medo.runtimeagentoperations.runtimedatasetbindingcatalog.RuntimeDatasetBindingCatalogReadModel
import tech.medo.runtimeagentoperations.runtimedatasetbindingcatalog.RuntimeDatasetBindingCatalogReadModelCriteria
import tech.medo.runtimeagentoperations.runtimedatasetbindingcatalog.RuntimeDatasetBindingCatalogReadModelProjection
import tech.medo.runtimeagentoperations.runtimedatasetbindingcatalog.RuntimeDatasetBindingCatalogReadModelRepository
import org.mockito.Mockito.*
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.nio.file.Files
import tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.startroundexecution.*
import tech.medo.runtimeagentoperations.datasetcapability.*
import tech.medo.runtimeagentoperations.domain.types.FeatureDefinition
import tech.medo.runtimeagentoperations.domain.types.LabelDefinition
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

class LocalAcceptExecutionPlanAdapterTest {
    private val runtimeId = UUID.fromString("11111111-1111-4111-8111-111111111111")
    private val organizationId = UUID.fromString("22222222-2222-4222-8222-222222222222")

    @Test
    fun rejectsUnapprovedDatasetEvenWithMatchingBinding() {
        val adapter = LocalAcceptExecutionPlanAdapter(
            { _, _ -> false },
            bindingRepository(binding(runtimeId = runtimeId, organizationId = organizationId)),
            checks(),
        )
        val result = adapter.execute(input()) as AcceptExecutionPlanResult.Rejected
        assertTrue(result.rejectionReasons.any { "not approved" in it })
    }

    @Test
    fun acceptsWhenLocalRequirementsAreSatisfied() {
        val adapter = LocalAcceptExecutionPlanAdapter(
            { _, _ -> true },
            bindingRepository = bindingRepository(
                binding(runtimeId = runtimeId, organizationId = organizationId)
            ),
            preflight = checks()
        )

        val result = adapter.execute(input())

        assertTrue(result is AcceptExecutionPlanResult.Succeeded)
        result as AcceptExecutionPlanResult.Succeeded
        assertEquals(true, result.localExecutionRequirementsSatisfied)
        assertEquals(true, result.runtimeIdentityMatched)
        assertEquals(true, result.runtimeDatasetBindingAvailable)
        assertEquals(true, result.datasetAccessValidated)
        assertEquals(true, result.runtimeAgentIdle)
    }

    @Test
    fun rejectsWhenRuntimeDatasetBindingIsMissing() {
        val adapter = LocalAcceptExecutionPlanAdapter(
            { _, _ -> true },
            bindingRepository = bindingRepository(),
            preflight = checks()
        )

        val result = adapter.execute(input())

        assertTrue(result is AcceptExecutionPlanResult.Rejected)
        result as AcceptExecutionPlanResult.Rejected
        assertEquals(false, result.localExecutionRequirementsSatisfied)
        assertEquals(false, result.runtimeDatasetBindingAvailable)
        assertTrue(result.rejectionReasons.any { it.contains("No runtime dataset binding") })
    }

    @Test
    fun rejectsMissingPlanDatasetAndAmbiguousBindingsWithoutFallingBack() {
        val first = binding(runtimeId, organizationId)
        val adapter = LocalAcceptExecutionPlanAdapter(
            { _, _ -> true },
            bindingRepository(first, first.copy(runtimeDatasetBindingId = UUID.randomUUID(), filePath = "/data/duplicate.csv")),
            checks()
        )
        for (plan in listOf(input(), input().copy(datasetId = null), input().copy(datasetId = UUID.randomUUID()))) {
            assertTrue(adapter.execute(plan) is AcceptExecutionPlanResult.Rejected)
        }
    }

    @TempDir lateinit var root: Path
    private val spec = """{"features":["age"],"label":"y"}"""

    @Test fun resolvesUploadedWeightsWithoutRewritingOtherUris() {
        val properties = LocalRuntimeEngineProperties(supportUrl = "http://support:8080/")
        val id = UUID.randomUUID()
        assertEquals("http://support:8080/api/files/$id/content", properties.modelLocation("file://$id"))
        assertEquals("file:///workspace/model.pt", properties.modelLocation("file:///workspace/model.pt"))
        assertEquals("https://models/model.pt", properties.modelLocation("https://models/model.pt"))
    }

    @Test fun verifiesSequenceDimensionsAgainstLocalStatistics() {
        val file = binding(runtimeId, organizationId)
        val mapping = """{"channels":[["age"]],"staticFields":[],"label":"y"}"""
        val plan = input().copy(baseModelPlugin = "PYTORCH_LSTM_CLASSIFIER", baseModelFormat = "PYTORCH_STATE_DICT",
            runtimeEnginePluginProfile = "pytorch-tabular", modelInputConfig = mapping)
        val adapter = LocalAcceptExecutionPlanAdapter({ _, _ -> true }, bindingRepository(file),
            checks("FED_AVG_PYTORCH_STATE_DICT", mapping, plan))
        val sidecar = root.resolve("data.csv.schema.json")
        val fixed = mapping.dropLast(1) + ""","preprocessing":{"method":"STANDARDIZE_V1","missing":"MASK","mean":[4],"std":[2]}}"""
        fun withMapping(raw: String): AcceptExecutionPlanResult {
            val candidate = plan.copy(modelInputConfig = raw)
            return LocalAcceptExecutionPlanAdapter({ _, _ -> true }, bindingRepository(file),
                checks("FED_AVG_PYTORCH_STATE_DICT", raw, candidate)).execute(candidate)
        }
        assertTrue(withMapping(fixed) is AcceptExecutionPlanResult.Succeeded)
        assertTrue(withMapping(fixed.replace("[4]", "[4,5]")) is AcceptExecutionPlanResult.Rejected)
        val valid = """{"staticFeatures":[],"stats":[[0],[1],[],[]]}"""
        Files.writeString(sidecar, valid)
        assertTrue(adapter.execute(plan) is AcceptExecutionPlanResult.Succeeded)
        val gru = plan.copy(baseModelPlugin = "PYTORCH_GRU_CLASSIFIER")
        val gruAdapter = LocalAcceptExecutionPlanAdapter({ _, _ -> true }, bindingRepository(file),
            checks("FED_AVG_PYTORCH_STATE_DICT", mapping, gru))
        assertTrue(gruAdapter.execute(gru) is AcceptExecutionPlanResult.Succeeded)
        Files.writeString(sidecar, """{"modelPlugin":"PYTORCH_LSTM_CLASSIFIER",${valid.drop(1)}""")
        assertTrue(gruAdapter.execute(gru) is AcceptExecutionPlanResult.Succeeded)
        Files.writeString(sidecar, valid.replace("[1]", "[1,2]"))
        val rejected = adapter.execute(plan) as AcceptExecutionPlanResult.Rejected
        assertTrue(rejected.rejectionReasons.any { "dimensions" in it })
    }

    private fun checks(algorithm: String = "FED_AVG_JSON", mapping: String = spec, plan: AcceptExecutionPlanInput = input()): ExecutionPlanPreflight {
        val repo = mock(DatasetCapabilityReadModelRepository::class.java)
        val schema = DatasetCapabilityReadModelProjection().apply {
            featureSchemaId = plan.featureSchemaId
            features = listOf(FeatureDefinition("age", "INTEGER", true, false, null, emptyList(), null, false, false, null, emptyList()))
            labels = listOf(LabelDefinition("y", "INTEGER", 2, emptyList(), false, null, emptyList(), null))
        }
        `when`(repo.findById(plan.datasetId!!)).thenReturn(schema.toReadModel())
        return ExecutionPlanPreflight({ ExecutionTrainingParameters(1, 0.1, 8, algorithm, plan.baseModelPlugin, mapping) },
            repo, LocalRuntimeEngineProperties())
    }

    @Test fun rejectsIncompatibleInputsBeforeTraining() {
        val file = binding(runtimeId, organizationId)
        val plan = input()
        fun rejected(candidate: AcceptExecutionPlanInput, reason: String, algorithm: String = "FED_AVG_JSON") {
            val adapter = LocalAcceptExecutionPlanAdapter({ _, _ -> true }, bindingRepository(file), checks(algorithm))
            val result = adapter.execute(candidate) as AcceptExecutionPlanResult.Rejected
            assertTrue(result.rejectionReasons.any { reason in it }, result.rejectionReasons.toString())
        }
        rejected(plan.copy(runtimeEnginePluginProfile = "pytorch-vision"), "Engine profile")
        rejected(plan.copy(baseModelPlugin = "RESNET", runtimeEnginePluginProfile = "vision"), "cannot train on CSV")
        rejected(plan.copy(baseModelPlugin = "UNKNOWN"), "Unknown models")
        rejected(plan.copy(modelInputConfig = "{}"), "Invalid modelInputConfig")
        rejected(plan.copy(baseModelFormat = "ONNX"), "incompatible")
        rejected(plan.copy(baseModelArtifactUri = ""), "artifact")
        rejected(plan, "incompatible", "FEDAMP")
        rejected(plan.copy(secureAggregationRequired = true), "Paillier")
        Files.writeString(root.resolve("data.csv"), "other,y\n1,0\n")
        rejected(plan, "feature: age")
        Files.delete(root.resolve("data.csv"))
        rejected(plan, "not readable")
    }

    private fun input(): AcceptExecutionPlanInput =
        AcceptExecutionPlanInput(
            datasetId = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb"),
            executionPlanId = UUID.fromString("33333333-3333-4333-8333-333333333333"),
            roundExecutionId = UUID.fromString("33333333-3333-4333-8333-333333333333"),
            executionSessionId = UUID.fromString("44444444-4444-4444-8444-444444444444"),
            trainingJobId = UUID.fromString("55555555-5555-4555-8555-555555555555"),
            trainingRunConfigurationId = UUID.fromString("66666666-6666-4666-8666-666666666666"),
            featureSchemaId = UUID.fromString("77777777-7777-4777-8777-777777777777"),
            roundId = UUID.fromString("88888888-8888-4888-8888-888888888888"),
            roundNumber = 1,
            runtimeId = runtimeId,
            organizationId = organizationId,
            personalizationMode = "GLOBAL_ONLY",
            personalizationScope = "FEDERATION",
            personalizedArtifactPolicy = "NONE",
            personalizationMetric = null,
            minimumPersonalizationLift = BigDecimal.ZERO,
            personalizationTargetType = null,
            personalizationTargetId = null,
            personalizationCohortId = null,
            personalizationProfileId = null,
            baseModelId = UUID.fromString("99999999-9999-4999-8999-999999999999"),
            baseModelArtifactUri = "builtin://runtime-engine/model/logistic:1",
            baseModelRegistryRef = "oci://registry.example.com/fl",
            modelInputConfig = spec,
            baseModelPlugin = "SKLEARN_LOGISTIC_REGRESSION",
            baseModelFormat = "JSON",
            baseModelArtifactDigest = "sha256:abc",
            baseModelSignatureUri = "oci://registry.example.com/fl/model.sig",
            personalizedBaseModelId = null,
            personalizedBaseModelArtifactUri = null,
            personalizedBaseModelArtifactDigest = null,
            runtimeEngineProfileId = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb"),
            runtimeEngineProfileName = "PyTorch Vision Runtime",
            runtimeEnginePluginProfile = "sklearn",
            runtimeEngineImage = "registry.example.com/runtime-engine:pytorch-vision",
            runtimeEngineImageDigest = "sha256:runtime-engine",
            secureAggregationRequired = false,
            secureAggregationSessionId = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"),
            encryptionScheme = "PAILLIER",
            publicKeyVersion = "local-dev-v1",
            publicKeyRef = "local://secure-aggregation/public-keys/local-dev-v1",
            encryptedParameterScale = 1000000
        )

    private fun binding(
        runtimeId: UUID,
        organizationId: UUID
    ): RuntimeDatasetBindingCatalogReadModel =
        RuntimeDatasetBindingCatalogReadModel(
            runtimeDatasetBindingId = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"),
            datasetId = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb"),
            organizationId = organizationId,
            runtimeId = runtimeId,
            organizationName = "Test Organization",
            featureSchemaId = UUID.fromString("77777777-7777-4777-8777-777777777777"),
            featureDomain = "credit-risk",
            featureSchemaVersion = "v1",
            datasetName = "credit-risk",
            runtimeName = "local runtime",
            filePath = Files.writeString(root.resolve("data.csv"), "age,y\n1,0\n").toString(),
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
        vararg bindings: RuntimeDatasetBindingCatalogReadModel
    ): RuntimeDatasetBindingCatalogReadModelRepository =
        object : RuntimeDatasetBindingCatalogReadModelRepository {
            override fun findAll(pageable: Pageable): Page<RuntimeDatasetBindingCatalogReadModel> =
                PageImpl(bindings.toList())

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

}
