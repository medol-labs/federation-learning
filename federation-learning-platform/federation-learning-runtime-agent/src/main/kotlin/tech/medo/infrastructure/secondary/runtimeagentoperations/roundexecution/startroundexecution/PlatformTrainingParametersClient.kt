package tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.startroundexecution

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import tech.medo.shared.security.MedolFeignSecurityConfiguration
import java.util.UUID

@FeignClient(
    name = "executionTrainingParametersClient",
    url = "\${runtime-agent.training-configuration.platform-url:\${runtime-agent.feature-schema-lookup.platform-url:http://localhost:8081}}",
    configuration = [MedolFeignSecurityConfiguration::class]
)
fun interface PlatformTrainingParametersClient {
    @GetMapping("/trainingrunconfiguration/trainingrunconfigurationcatalog/{id}")
    fun get(@PathVariable("id") id: UUID): ExecutionTrainingParameters
}

data class ExecutionTrainingParameters(
    val localEpochs: Int,
    val learningRate: Double,
    val batchSize: Int = 32,
    val aggregationAlgorithm: String? = null,
    val initialModelPlugin: String? = null,
    val modelInputConfig: String? = null,
    val optimizer: String? = null,
    val lossFunction: String? = null,
    val gradientClippingNorm: Double? = null,
) {
    init {
        require(batchSize > 0 && localEpochs > 0 && learningRate.isFinite() && learningRate > 0)
        require(gradientClippingNorm == null || gradientClippingNorm.isFinite() && gradientClippingNorm > 0) {
            "gradientClippingNorm must be positive"
        }
    }

    fun engineParameters(): Map<String, Any> = buildMap {
        put("epochs", localEpochs)
        put("epoch", localEpochs)
        put("batchSize", batchSize)
        put("learningRate", learningRate)
        optimizer?.let { put("optimizer", it) }
        lossFunction?.let { put("lossFunction", it) }
        gradientClippingNorm?.let { put("gradientClippingNorm", it) }
    }
}
