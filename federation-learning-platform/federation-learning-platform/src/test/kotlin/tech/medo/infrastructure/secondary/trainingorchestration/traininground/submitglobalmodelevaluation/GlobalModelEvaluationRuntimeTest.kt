package tech.medo.infrastructure.secondary.trainingorchestration.traininground.submitglobalmodelevaluation

import io.fabric8.kubernetes.api.model.ServiceList
import io.fabric8.kubernetes.api.model.batch.v1.JobList
import io.fabric8.kubernetes.client.dsl.NonNamespaceOperation
import io.fabric8.kubernetes.client.dsl.ScalableResource
import io.fabric8.kubernetes.client.dsl.ServiceResource
import io.fabric8.kubernetes.api.model.Service
import io.fabric8.kubernetes.api.model.batch.v1.Job
import io.fabric8.kubernetes.api.model.batch.v1.JobBuilder
import io.fabric8.kubernetes.client.KubernetesClient
import java.math.BigDecimal
import java.time.Duration
import java.util.UUID
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.*
import tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.completehomomorphicaggregationsession.AggregationRuntimeProperties
import tech.medo.trainingorchestration.runtimeengineprofilecatalog.RuntimeEngineProfileCatalogReadModelRepository
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelProjection
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelRepository
import tech.medo.trainingorchestration.submitglobalmodelevaluation.SubmitGlobalModelEvaluationInput

class GlobalModelEvaluationRuntimeTest {
    private val client = mock(KubernetesClient::class.java, RETURNS_DEEP_STUBS)
    private val configurations = mock(TrainingRunConfigurationCatalogReadModelRepository::class.java)
    private val profiles = mock(RuntimeEngineProfileCatalogReadModelRepository::class.java)
    private val input = SubmitGlobalModelEvaluationInput(
        UUID.randomUUID(), UUID.randomUUID(), "Test", UUID.randomUUID(), UUID.randomUUID(), 1, 1,
        BigDecimal.ZERO, UUID.randomUUID(), "SKLEARN_LOGISTIC_REGRESSION", "http://support/api/files/model/content",
        "registry", "JSON", "a".repeat(64), null
    )

    private fun runtime(timeout: Duration = Duration.ofMinutes(5), ready: Boolean = true): GlobalModelEvaluationRuntime {
        `when`(configurations.findProjectionById(input.trainingRunConfigurationId)).thenReturn(
            TrainingRunConfigurationCatalogReadModelProjection().apply {
                featureSchemaId = input.featureSchemaId
                runtimeEngineImage = "zot.test/fl/engine:sklearn"
                runtimeEngineImageDigest = "sha256:" + "b".repeat(64)
                runtimeEnginePluginProfile = "sklearn"
            }
        )
        @Suppress("UNCHECKED_CAST")
        val jobs = mock(NonNamespaceOperation::class.java, RETURNS_DEEP_STUBS) as NonNamespaceOperation<Job, JobList, ScalableResource<Job>>
        @Suppress("UNCHECKED_CAST")
        val services = mock(NonNamespaceOperation::class.java, RETURNS_DEEP_STUBS) as NonNamespaceOperation<Service, ServiceList, ServiceResource<Service>>
        `when`(client.batch().v1().jobs().inNamespace("platform")).thenReturn(jobs)
        `when`(client.services().inNamespace("platform")).thenReturn(services)
        @Suppress("UNCHECKED_CAST")
        val jobResource = mock(ScalableResource::class.java) as ScalableResource<Job>
        @Suppress("UNCHECKED_CAST")
        val serviceResource = mock(ServiceResource::class.java) as ServiceResource<Service>
        `when`(jobs.resource(any(Job::class.java))).thenReturn(jobResource)
        `when`(jobs.withName(anyString())).thenReturn(jobResource)
        `when`(services.resource(any(Service::class.java))).thenReturn(serviceResource)
        `when`(services.withName(anyString())).thenReturn(serviceResource)
        `when`(jobResource.create()).thenReturn(
            JobBuilder().withNewMetadata().withUid("evaluation-uid").endMetadata().build())
        `when`(jobResource.get()).thenReturn(JobBuilder().withNewStatus().withReady(if (ready) 1 else 0).endStatus().build())
        return GlobalModelEvaluationRuntime(GlobalModelEvaluationProperties(mode = "kubernetes", namespace = "platform",
            nodeName = "platform-node", startupTimeout = timeout), AggregationRuntimeProperties(), client, configurations, profiles)
    }

    @Test
    fun `uses locked business image and fixed schema holdout then cleans up`() {
        val runtime = runtime()
        val endpoint = runtime.withEndpoint(input) { it }
        val jobs = client.batch().v1().jobs().inNamespace("platform")
        val captured = ArgumentCaptor.forClass(Job::class.java)
        verify(jobs).resource(captured.capture())
        val job = captured.value
        val pod = job.spec.template.spec
        assertEquals("zot.test/fl/engine:sklearn@sha256:" + "b".repeat(64), pod.containers.single().image)
        assertEquals("/workspace/evaluation/${input.featureSchemaId}/manifest.json",
            pod.containers.single().env.single { it.name == "RUNTIME_ENGINE_EVALUATION_CONFIG" }.value)
        assertEquals(false, pod.automountServiceAccountToken)
        assertEquals(mapOf("kubernetes.io/hostname" to "platform-node"), pod.nodeSelector)
        assertEquals(60, job.spec.ttlSecondsAfterFinished)
        assertTrue(job.spec.activeDeadlineSeconds > 0)
        assertEquals("http://${job.metadata.name}.platform.svc.cluster.local:8080", endpoint)
        verify(jobs.withName(job.metadata.name)).delete()
        val services = client.services().inNamespace("platform")
        val service = ArgumentCaptor.forClass(Service::class.java)
        verify(services).resource(service.capture())
        assertEquals("evaluation-uid", service.value.metadata.ownerReferences.single().uid)
        verify(services.withName(job.metadata.name)).delete()
        verifyNoInteractions(profiles)
    }

    @Test
    fun `cleans up resources when evaluation fails`() {
        val runtime = runtime()
        assertThrows(IllegalStateException::class.java) { runtime.withEndpoint(input) { error("evaluation failed") } }
        val captured = ArgumentCaptor.forClass(Job::class.java)
        val jobs = client.batch().v1().jobs().inNamespace("platform")
        verify(jobs).resource(captured.capture())
        verify(jobs.withName(captured.value.metadata.name)).delete()
        verify(client.services().inNamespace("platform").withName(captured.value.metadata.name)).delete()
    }

    @Test
    fun `startup timeout cleans up job and service`() {
        val runtime = runtime(Duration.ZERO, ready = false)
        val error = assertThrows(IllegalStateException::class.java) {
            runtime.withEndpoint(input) { fail<String>("unready engine must not receive evaluation") }
        }
        assertTrue(error.message!!.contains("did not become ready"))
        val captured = ArgumentCaptor.forClass(Job::class.java)
        val jobs = client.batch().v1().jobs().inNamespace("platform")
        verify(jobs).resource(captured.capture())
        verify(jobs.withName(captured.value.metadata.name)).delete()
        verify(client.services().inNamespace("platform").withName(captured.value.metadata.name)).delete()
    }

}
