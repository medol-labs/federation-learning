package tech.medo.infrastructure.secondary.modelrepository.modelartifact

import com.fasterxml.jackson.databind.ObjectMapper
import java.util.UUID
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.mockito.Mockito.any
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.*
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.web.client.RestClient
import tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.completehomomorphicaggregationsession.AggregationRuntimeProperties
import tech.medo.infrastructure.secondary.trainingorchestration.traininground.submitglobalmodelevaluation.GlobalModelEvaluationProperties
import tech.medo.infrastructure.secondary.trainingorchestration.traininground.submitglobalmodelevaluation.GlobalModelEvaluationRuntime
import tech.medo.modelrepository.modelartifactcatalog.ModelArtifactCatalogReadModelProjection
import tech.medo.modelrepository.modelartifactcatalog.ModelArtifactCatalogReadModelRepository
import tech.medo.trainingorchestration.runtimeengineprofilecatalog.RuntimeEngineProfileCatalogReadModelRepository
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelRepository

class IndependentModelTestWorkerTest {
    @Test
    fun onlySelectedCheckpointWithPinnedDigestsIsEvaluated() {
        val builder = RestClient.builder()
        val server = MockRestServiceServer.bindTo(builder).build()
        val properties = AggregationRuntimeProperties(runtimeEngineEndpoint = "http://engine", supportEndpoint = "http://support")
        val runtime = GlobalModelEvaluationRuntime(GlobalModelEvaluationProperties(mode = "remote"), properties,
            mock(io.fabric8.kubernetes.client.KubernetesClient::class.java), mock(TrainingRunConfigurationCatalogReadModelRepository::class.java),
            mock(RuntimeEngineProfileCatalogReadModelRepository::class.java))
        val inboxes = mock(ArtifactMetadataInboxes::class.java)
        val rows = mock(ModelArtifactCatalogReadModelRepository::class.java)
        val tx = mock(org.springframework.transaction.PlatformTransactionManager::class.java)
        `when`(tx.getTransaction(any())).thenReturn(org.springframework.transaction.support.SimpleTransactionStatus())
        val worker = IndependentModelTest(inboxes, rows, TransactionTemplate(tx), ObjectMapper(), runtime, properties, builder)
        val id = UUID.randomUUID()
        val hash = "a".repeat(64)
        val row = ModelArtifactCatalogReadModelProjection().apply {
            modelId = id
            modelScope = "GLOBAL"
            modelArtifactDigest = "sha256:abc"
            trainingRunConfigurationId = UUID.randomUUID()
            featureSchemaId = UUID.randomUUID()
            validationDatasetVersion = "v1"
            validationDatasetDigest = "hash"
            evaluationSummary = """{"metrics":{"ACCURACY":0.8}}"""
            trainingSnapshot = """{"evaluationConfig":{"validationDataset":{"version":"v1","sha256":"hash"},
                "testDataset":{"id":"test","version":"v2","sha256":"$hash"}}}"""
        }
        assertThrows(IllegalArgumentException::class.java) { worker.evaluate(row) }
        row.selectedForJob = true
        for (digest in listOf("wrong", hash)) {
            server.expect(requestTo("http://support/api/files/$id/content")).andRespond(withSuccess("model", MediaType.APPLICATION_OCTET_STREAM))
            server.expect(requestTo("http://engine/evaluations/test")).andExpect(jsonPath("$.selectedForJob").value(true))
                .andRespond(withSuccess("""{"testDatasetVersion":"v2","testDatasetDigest":"$digest","modelArtifactDigest":"abc",
                    "evaluatedSampleCount":4,"truePositiveCount":2,"trueNegativeCount":1,"falsePositiveCount":0,"falseNegativeCount":1}""",
                    MediaType.APPLICATION_JSON))
        }
        val inbox = ArtifactMetadataInbox(id, UUID.randomUUID(), UUID.randomUUID(), "sha256:abc")
        inbox.testDueAt = java.time.Instant.EPOCH
        `when`(inboxes.findById(id)).thenReturn(java.util.Optional.of(inbox))
        `when`(rows.findProjectionById(id)).thenReturn(row)
        `when`(inboxes.findFirstByTestDueAtLessThanEqualOrderByTestDueAtAsc(any(java.time.Instant::class.java) ?: java.time.Instant.EPOCH))
            .thenAnswer { inbox.takeIf { it.testDueAt?.isBefore(java.time.Instant.now()) == true } }
        worker.runNext()
        assertEquals("RETRYING", inbox.testStatus)
        worker.runNext()
        assertEquals(1, inbox.testAttempts)
        inbox.testDueAt = java.time.Instant.EPOCH
        worker.runNext()
        worker.runNext()
        assertEquals(2, inbox.testAttempts)
        assertNull(inbox.testDueAt)
        val summary = ObjectMapper().readTree(row.evaluationSummary)
        assertEquals(0.8, summary.at("/metrics/ACCURACY").asDouble())
        assertEquals(0.75, summary.at("/independentTest/globalAccuracy").asDouble())
        assertEquals("SUCCEEDED", summary.at("/independentTest/status").asText())
        server.verify()
        worker.close()
    }
}
