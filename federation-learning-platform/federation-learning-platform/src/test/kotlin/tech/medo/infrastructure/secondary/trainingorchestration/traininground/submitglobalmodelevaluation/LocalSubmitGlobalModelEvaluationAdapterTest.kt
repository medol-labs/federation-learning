package tech.medo.infrastructure.secondary.trainingorchestration.traininground.submitglobalmodelevaluation

import java.math.BigDecimal
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import org.springframework.http.MediaType
import tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.completehomomorphicaggregationsession.AggregationRuntimeProperties
import tech.medo.trainingorchestration.submitglobalmodelevaluation.SubmitGlobalModelEvaluationInput
import tech.medo.trainingorchestration.submitglobalmodelevaluation.SubmitGlobalModelEvaluationResult
import io.fabric8.kubernetes.client.KubernetesClient
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelProjection
import tech.medo.infrastructure.secondary.runtimeprovisioning.runtimeagentendpointcatalog.RuntimeAgentEndpointResolver
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelRepository
import tech.medo.trainingorchestration.runtimeengineprofilecatalog.RuntimeEngineProfileCatalogReadModelRepository

class LocalSubmitGlobalModelEvaluationAdapterTest {
    @Test
    fun nonBinaryResultsPreserveMetricsWithoutBinaryCounts() {
        for (task in listOf("MULTICLASS_CLASSIFICATION", "MULTILABEL_CLASSIFICATION", "SEGMENTATION")) {
            val result = com.fasterxml.jackson.databind.ObjectMapper().createObjectNode()
                .put("taskType", task).put("evaluatedSampleCount", 2).put("correctSampleCount", 1)
                .put("evaluatedPixelCount", 100).put("correctPixelCount", 80)
                .put("validationDatasetVersion", "v1").put("validationDatasetDigest", "a".repeat(64))
            result.putObject("metrics").put("F1", 0.7)
            val value = evaluationResult(result, task)
            assertEquals(if (task == "SEGMENTATION") "0.8" else "0.5", value.globalAccuracy.toPlainString())
            assertEquals("F1", value.evaluationMetrics!!.observations.last().metricCode)
            assertEquals(null, value.truePositiveCount)
            org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException::class.java) {
                evaluationResult(result, "BINARY_CLASSIFICATION")
            }
        }
    }

    @Test
    fun returnsLocalEvaluationMetrics() = evaluate(false)

    @Test
    fun dispatchesBothPinnedParticipantsBeforeMerging() = evaluate(true)

    private fun evaluate(federated: Boolean) {
        val builder = RestClient.builder()
        val server = MockRestServiceServer.bindTo(builder).build()
        val digest = "a".repeat(64)
        val path = "/api/files/55555555-5555-4555-8555-555555555555/content"
        server.expect(requestTo("http://support$path")).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON))
        val endpoints = mock(RuntimeAgentEndpointResolver::class.java)
        val ids = listOf(UUID.randomUUID(), UUID.randomUUID())
        if (federated) ids.forEachIndexed { index, id ->
            `when`(endpoints.resolveConnectedEndpoint(id)).thenReturn("http://agent$index")
            server.expect(requestTo("http://agent$index/internal/evaluations/participant"))
                .andExpect(org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath("$.runtimeId").value(id.toString()))
                .andRespond(withSuccess("""{"runtimeId":"$id"}""", MediaType.APPLICATION_JSON))
        }
        server.expect(requestTo(if (federated) "http://engine/evaluations/merge" else "http://engine/evaluations")).andRespond(withSuccess(
            """{"modelArtifactDigest":"$digest","validationDatasetVersion":"v1","validationDatasetDigest":"$digest","evaluatedSampleCount":4,"truePositiveCount":1,"trueNegativeCount":2,"falsePositiveCount":1,"falseNegativeCount":0}""",
            MediaType.APPLICATION_JSON))
        val properties = AggregationRuntimeProperties(supportEndpoint = "http://support", runtimeEngineEndpoint = "http://engine")
        val configs = mock(TrainingRunConfigurationCatalogReadModelRepository::class.java)
        val runtime = GlobalModelEvaluationRuntime(GlobalModelEvaluationProperties(), properties,
            mock(KubernetesClient::class.java), configs,
            mock(RuntimeEngineProfileCatalogReadModelRepository::class.java))
        val adapter = LocalSubmitGlobalModelEvaluationAdapter(builder, properties, runtime, endpoints)
        val input = SubmitGlobalModelEvaluationInput(
            trainingJobId = UUID.fromString("11111111-1111-4111-8111-111111111111"),
            trainingRunConfigurationId = UUID.fromString("22222222-2222-4222-8222-222222222222"),
            trainingJobObjective = "Train fraud detection model",
            featureSchemaId = UUID.fromString("33333333-3333-4333-8333-333333333333"),
            roundId = UUID.fromString("44444444-4444-4444-8444-444444444444"),
            roundNumber = 1,
            maxRounds = 1,
            minimumAccuracy = BigDecimal("0.90"),
            aggregatedModelId = UUID.fromString("55555555-5555-4555-8555-555555555555"),
            modelPlugin = "SKLEARN_LOGISTIC_REGRESSION",
            aggregatedModelArtifactUri = "http://public$path",
            aggregatedModelRegistryRef = "local://federation-learning/global-models",
            modelFormat = "JSON",
            modelArtifactDigest = digest,
            aggregatedModelSignatureUri = null
        )

        `when`(configs.findProjectionById(input.trainingRunConfigurationId)).thenReturn(
            TrainingRunConfigurationCatalogReadModelProjection().apply {
                featureSchemaId = input.featureSchemaId
                if (federated) {
                    modelInputConfig = """{"taskType":"BINARY_CLASSIFICATION"}"""
                    evaluationConfig = """{"mode":"FEDERATED_VALIDATION","validationDatasetVersion":"v1",
                        "validationDatasets":{"${ids[0]}":{"version":"1","sha256":"$digest"},
                        "${ids[1]}":{"version":"2","sha256":"${"b".repeat(64)}"}}}"""
                }
            }
        )
        val result = adapter.execute(input)

        assertTrue(result is SubmitGlobalModelEvaluationResult.Succeeded)
        result as SubmitGlobalModelEvaluationResult.Succeeded
        assertEquals("0.75", result.globalAccuracy.toPlainString())
        org.junit.jupiter.api.Assertions.assertNull(result.globalFairnessScore)
        server.verify()
    }
}
