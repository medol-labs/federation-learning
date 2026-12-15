package tech.medo.infrastructure.secondary.trainingorchestration.traininground.submitglobalmodelevaluation

import io.fabric8.kubernetes.api.model.ServiceBuilder
import io.fabric8.kubernetes.api.model.batch.v1.JobBuilder
import io.fabric8.kubernetes.client.KubernetesClient
import java.time.Instant
import java.util.UUID
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Lazy
import org.springframework.stereotype.Component
import tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.completehomomorphicaggregationsession.AggregationRuntimeProperties
import tech.medo.shared.infrastructure.runtime.runtimeEngineImageReference
import tech.medo.trainingorchestration.runtimeengineprofilecatalog.RuntimeEngineProfileCatalogReadModelRepository
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelRepository
import tech.medo.trainingorchestration.submitglobalmodelevaluation.SubmitGlobalModelEvaluationInput

@Component
class GlobalModelEvaluationRuntime(
    private val properties: GlobalModelEvaluationProperties,
    private val aggregation: AggregationRuntimeProperties,
    @Lazy private val client: KubernetesClient,
    private val configurations: TrainingRunConfigurationCatalogReadModelRepository,
    private val profiles: RuntimeEngineProfileCatalogReadModelRepository
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun <T> withEndpoint(input: SubmitGlobalModelEvaluationInput, action: (String) -> T): T {
        if (properties.mode.equals("remote", ignoreCase = true)) return action(aggregation.requireRuntimeEngineEndpoint())
        require(properties.mode.lowercase() in setOf("kubernetes", "k3s")) { "Unsupported global evaluation mode: ${properties.mode}" }
        val configuration = requireNotNull(configurations.findProjectionById(input.trainingRunConfigurationId)) {
            "Training run configuration ${input.trainingRunConfigurationId} is not available for evaluation."
        }
        require(configuration.featureSchemaId == input.featureSchemaId) { "Evaluation feature schema differs from training configuration." }
        // Locked configuration snapshots keep evaluation on the same image as training.
        val snapshotImage = configuration.runtimeEngineImage?.takeIf(String::isNotBlank)
        val profile = if (snapshotImage == null) profiles.findProjectionById(requireNotNull(configuration.runtimeEngineProfileId)) else null
        val image = runtimeEngineImageReference(
            requireNotNull(snapshotImage ?: profile?.runtimeEngineImage) { "Evaluation requires a configured runtime engine image." },
            if (snapshotImage != null) configuration.runtimeEngineImageDigest else profile?.imageDigest
        )
        val pluginProfile = requireNotNull(configuration.runtimeEnginePluginProfile?.takeIf(String::isNotBlank) ?: profile?.pluginProfile) {
            "Evaluation requires a runtime engine plugin profile."
        }
        val name = "global-eval-${input.roundId.toString().replace("-", "")}-${UUID.randomUUID().toString().take(8)}"
        val labels = mapOf("app" to name, "medol.dev/evaluation-round-id" to input.roundId.toString())
        val jobs = client.batch().v1().jobs().inNamespace(properties.namespace)
        val services = client.services().inNamespace(properties.namespace)
        val job = JobBuilder()
            .withNewMetadata().withName(name).withNamespace(properties.namespace).withLabels<String, String>(labels).endMetadata()
            .withNewSpec().withBackoffLimit(0).withTtlSecondsAfterFinished(60)
            .withActiveDeadlineSeconds((properties.startupTimeout + properties.executionTimeout).seconds.coerceAtLeast(1))
            .withNewTemplate().withNewMetadata().withLabels<String, String>(labels).endMetadata()
            .withNewSpec().withRestartPolicy("Never").withServiceAccountName(properties.serviceAccountName)
            .withAutomountServiceAccountToken(false)
            .apply { if (properties.nodeName.isNotBlank()) addToNodeSelector("kubernetes.io/hostname", properties.nodeName) }
            .addNewContainer().withName("runtime-engine").withImage(image).withImagePullPolicy("IfNotPresent")
            .addNewPort().withName("http").withContainerPort(8080).endPort()
            .addNewEnv().withName("RUNTIME_ENGINE_HOST").withValue("0.0.0.0").endEnv()
            .addNewEnv().withName("RUNTIME_ENGINE_PORT").withValue("8080").endEnv()
            .addNewEnv().withName("RUNTIME_ENGINE_PLUGIN_PROFILE").withValue(pluginProfile).endEnv()
            .addNewEnv().withName("RUNTIME_ENGINE_EVALUATION_CONFIG").withValue("/workspace/evaluation/${input.featureSchemaId}/manifest.json").endEnv()
            .addNewVolumeMount().withName("evaluation-data").withMountPath("/workspace/evaluation").withReadOnly(true).endVolumeMount()
            .withNewReadinessProbe().withNewHttpGet().withPath("/healthz").withNewPort(8080).endHttpGet()
            .withPeriodSeconds(2).withTimeoutSeconds(2).endReadinessProbe()
            .endContainer()
            .addNewVolume().withName("evaluation-data").withNewHostPath().withPath(properties.datasetHostPath).withType("Directory").endHostPath().endVolume()
            .endSpec().endTemplate().endSpec().build()
        try {
            val created = jobs.resource(job).create()
            val service = ServiceBuilder().withNewMetadata().withName(name).withNamespace(properties.namespace)
                .addNewOwnerReference().withApiVersion("batch/v1").withKind("Job").withName(name).withUid(created.metadata.uid).endOwnerReference()
                .endMetadata().withNewSpec().withSelector<String, String>(labels)
                .addNewPort().withName("http").withPort(8080).withNewTargetPort(8080).endPort().endSpec().build()
            services.resource(service).create()
            val deadline = Instant.now().plus(properties.startupTimeout)
            while (true) {
                val status = jobs.withName(name).get()?.status
                check((status?.failed ?: 0) == 0) { "Evaluation engine Job $name failed: ${status?.conditions}" }
                if ((status?.ready ?: 0) > 0) break
                check(Instant.now().isBefore(deadline)) { "Evaluation engine Job $name did not become ready within ${properties.startupTimeout}." }
                Thread.sleep(properties.pollInterval.toMillis().coerceAtLeast(100))
            }
            log.info("Global evaluation engine ready. roundId={}, job={}, image={}", input.roundId, name, image)
            return action("http://$name.${properties.namespace}.svc.cluster.local:8080")
        } finally {
            runCatching { services.withName(name).delete() }.onFailure { log.warn("Could not delete evaluation Service {}", name, it) }
            runCatching { jobs.withName(name).delete() }.onFailure { log.warn("Could not delete evaluation Job {}", name, it) }
        }
    }
}
