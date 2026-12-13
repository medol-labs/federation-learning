package tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.startroundexecution

import io.fabric8.kubernetes.api.model.ContainerBuilder
import io.fabric8.kubernetes.api.model.ServiceBuilder
import io.fabric8.kubernetes.api.model.TolerationBuilder
import io.fabric8.kubernetes.api.model.VolumeBuilder
import io.fabric8.kubernetes.api.model.VolumeMountBuilder
import io.fabric8.kubernetes.api.model.apps.DeploymentBuilder
import io.fabric8.kubernetes.client.KubernetesClient
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.springframework.beans.factory.annotation.Value
import java.time.Duration
import java.time.Instant

@Component
class KubernetesRuntimeEngineManager(
    private val properties: LocalRuntimeEngineProperties,
    private val client: KubernetesClient,
    @Value("\${medol.security.internal-token:}")
    private val internalToken: String = "",
    @Value("\${secure-aggregation.runtime-credential-secret:}")
    private val runtimeCredentialSecret: String = ""
) : RuntimeEngineResourceManager {
    internal fun engineContainer(image: String) = ContainerBuilder()
            .withName("runtime-engine")
            .withImage(image)
            .withImagePullPolicy(properties.kubernetesImagePullPolicy)
            .addNewPort().withName("http").withContainerPort(properties.kubernetesContainerPort).endPort()
            .addNewEnv().withName("RUNTIME_ENGINE_ROOT").withValue(properties.runtimeRoot).endEnv()
            .addNewEnv().withName("MEDOL_SECURITY_INTERNAL_TOKEN").withValue(internalToken).endEnv()
            .apply {
                if (properties.kubernetesCaSecret.isNotBlank()) {
                    addNewEnv().withName("SSL_CERT_FILE").withValue("/etc/runtime-ca/ca-bundle.pem").endEnv()
                    addNewEnv().withName("REQUESTS_CA_BUNDLE").withValue("/etc/runtime-ca/ca-bundle.pem").endEnv()
                    addToVolumeMounts(VolumeMountBuilder().withName("runtime-ca").withMountPath("/etc/runtime-ca").withReadOnly(true).build())
                }
            }
            .apply {
                if (runtimeCredentialSecret.isNotBlank()) addToVolumeMounts(
                    VolumeMountBuilder().withName("custody-enrollment").withMountPath("/run/secrets/custody-runtime").withReadOnly(true).build()
                )
            }
            .addToVolumeMounts(
                VolumeMountBuilder().withName("datasets").withMountPath(properties.datasetContainerRoot).withReadOnly(true).build(),
                VolumeMountBuilder().withName("runtime-work").withMountPath(properties.runtimeRoot).build()
            )
            .build()

    override fun ensureStarted(jobId: String, image: String) {
        val name = properties.kubernetesResourceName(jobId)
        val labels = mapOf("app" to name, "medol.dev/runtime-engine-job-id" to jobId)
        val container = engineContainer(image)
        val podSpec = DeploymentBuilder()
            .withNewMetadata().withName(name).withNamespace(properties.kubernetesNamespace).addToLabels(labels).endMetadata()
            .withNewSpec()
            .withReplicas(1)
            .withNewSelector().addToMatchLabels(labels).endSelector()
            .withNewTemplate()
            .withNewMetadata().addToLabels(labels).endMetadata()
            .withNewSpec()
            .withServiceAccountName(properties.kubernetesServiceAccountName)
            .addToNodeSelector(nodeSelector())
            .withTolerations(
                TolerationBuilder()
                    .withKey("medol.dev/runtime-only")
                    .withOperator("Equal")
                    .withValue("true")
                    .withEffect("NoSchedule")
                    .build()
            )
            .withContainers(container)
            .withVolumes(
                VolumeBuilder()
                    .withName("datasets")
                    .withNewHostPath()
                    .withPath(properties.kubernetesDatasetHostPath)
                    .withType("DirectoryOrCreate")
                    .endHostPath()
                    .build(),
                VolumeBuilder()
                    .withName("runtime-work")
                    .withNewHostPath()
                    .withPath(properties.kubernetesRuntimeHostPath)
                    .withType("DirectoryOrCreate")
                    .endHostPath()
                    .build()
            )
            .apply {
                if (properties.kubernetesCaSecret.isNotBlank()) addToVolumes(
                    VolumeBuilder().withName("runtime-ca").withNewSecret().withSecretName(properties.kubernetesCaSecret).endSecret().build()
                )
                if (runtimeCredentialSecret.isNotBlank()) addToVolumes(
                    VolumeBuilder().withName("custody-enrollment").withNewSecret().withSecretName(runtimeCredentialSecret).endSecret().build()
                )
            }
            .endSpec()
            .endTemplate()
            .endSpec()
            .build()
        val service = ServiceBuilder()
            .withNewMetadata().withName(name).withNamespace(properties.kubernetesNamespace).addToLabels(labels).endMetadata()
            .withNewSpec()
            .addToSelector(labels)
            .addNewPort()
            .withName("http")
            .withPort(properties.kubernetesContainerPort)
            .withNewTargetPort(properties.kubernetesContainerPort)
            .endPort()
            .endSpec()
            .build()

        client.apps().deployments().inNamespace(properties.kubernetesNamespace).resource(podSpec).createOrReplace()
        client.services().inNamespace(properties.kubernetesNamespace).resource(service).createOrReplace()
        awaitReady(name, labels)
        log.info(
            "Runtime engine Kubernetes resources are ready. jobId={}, deployment={}, namespace={}",
            jobId,
            name,
            properties.kubernetesNamespace
        )
    }

    override fun delete(jobId: String) {
        val name = properties.kubernetesResourceName(jobId)
        client.services().inNamespace(properties.kubernetesNamespace).withName(name).delete()
        client.apps().deployments().inNamespace(properties.kubernetesNamespace).withName(name).delete()
        log.info("Deleted runtime engine Kubernetes resources. jobId={}, name={}", jobId, name)
    }

    private fun nodeSelector(): Map<String, String> = buildMap {
        put("medol.dev/node-role", "runtime")
        properties.kubernetesRuntimeInfrastructureId.takeIf { it.isNotBlank() }?.let {
            put("medol.dev/runtime-infrastructure-id", it)
        }
    }

    private fun awaitReady(name: String, labels: Map<String, String>) {
        val timeout = properties.healthTimeout.coerceAtLeast(Duration.ofSeconds(1))
        val deadline = Instant.now().plus(timeout)
        while (Instant.now().isBefore(deadline)) {
            val deployment = client.apps().deployments().inNamespace(properties.kubernetesNamespace).withName(name).get()
            if ((deployment?.status?.availableReplicas ?: 0) >= 1) return
            Thread.sleep(properties.healthPollInterval.coerceAtLeast(Duration.ofMillis(200)).toMillis())
        }
        throw IllegalStateException(
            "Runtime engine Deployment $name did not become ready within $timeout. " +
                runtimeEngineDiagnostics(name, labels)
        )
    }

    private fun runtimeEngineDiagnostics(name: String, labels: Map<String, String>): String = runCatching {
        val deployment = client.apps().deployments().inNamespace(properties.kubernetesNamespace).withName(name).get()
        val deploymentStatus = deployment?.status?.let {
            "deploymentStatus=replicas=${it.replicas}, ready=${it.readyReplicas}, available=${it.availableReplicas}, unavailable=${it.unavailableReplicas}"
        } ?: "deploymentStatus=missing"
        val pods = client.pods().inNamespace(properties.kubernetesNamespace).withLabels(labels).list().items
        val podStatus = if (pods.isEmpty()) {
            "pods=[]"
        } else {
            "pods=[" + pods.joinToString("; ") { pod ->
                val status = pod.status
                val waiting = status?.containerStatuses
                    ?.mapNotNull { containerStatus ->
                        containerStatus.state?.waiting?.let { waiting ->
                            "${containerStatus.name}:waiting(${waiting.reason ?: "unknown"}: ${waiting.message ?: ""})"
                        } ?: containerStatus.state?.terminated?.let { terminated ->
                            "${containerStatus.name}:terminated(${terminated.reason ?: "unknown"} exitCode=${terminated.exitCode}: ${terminated.message ?: ""})"
                        }
                    }
                    ?.joinToString(", ")
                    ?.takeIf { it.isNotBlank() }
                "${pod.metadata?.name}:phase=${status?.phase ?: "unknown"}, node=${pod.spec?.nodeName ?: "unscheduled"}" +
                    (waiting?.let { ", containers=$it" } ?: "")
            } + "]"
        }
        "$deploymentStatus, $podStatus"
    }.getOrElse {
        "diagnosticsUnavailable=${it.message}"
    }

    companion object {
        private val log = LoggerFactory.getLogger(KubernetesRuntimeEngineManager::class.java)
    }
}

interface RuntimeEngineResourceManager {
    fun ensureStarted(jobId: String, image: String)

    fun delete(jobId: String)
}
