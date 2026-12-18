package tech.medo.infrastructure.secondary.trainingorchestration.traininground.submitglobalmodelevaluation

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import java.util.UUID
import tech.medo.domain.trainingorchestration.evaluationConfig
import tech.medo.infrastructure.secondary.runtimeprovisioning.runtimeagentendpointcatalog.RuntimeAgentEndpointResolver
import tech.medo.trainingorchestration.domain.types.GlobalEvaluationMetric
import tech.medo.trainingorchestration.domain.types.GlobalEvaluationMetrics
import java.net.URI
import java.util.Base64
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.completehomomorphicaggregationsession.AggregationRuntimeProperties
import tech.medo.trainingorchestration.submitglobalmodelevaluation.SubmitGlobalModelEvaluationInput
import tech.medo.trainingorchestration.submitglobalmodelevaluation.SubmitGlobalModelEvaluationResult
import tech.medo.trainingorchestration.submitglobalmodelevaluation.SubmitGlobalModelEvaluationService

@Component
class LocalSubmitGlobalModelEvaluationAdapter(
    builder: RestClient.Builder,
    private val properties: AggregationRuntimeProperties,
    private val engines: GlobalModelEvaluationRuntime,
    private val endpoints: RuntimeAgentEndpointResolver
) : SubmitGlobalModelEvaluationService {
    private val client = builder.build()

    override fun supports(input: SubmitGlobalModelEvaluationInput): Boolean = true

    override fun execute(input: SubmitGlobalModelEvaluationInput): SubmitGlobalModelEvaluationResult {
        val path = "/api/files/${input.aggregatedModelId}/content"
        require(URI.create(input.aggregatedModelArtifactUri).path.endsWith(path)) { "Unexpected aggregate file reference" }
        val model = requireNotNull(client.get().uri(properties.supportEndpoint.trimEnd('/') + path)
            .header("X-MEDOL-INTERNAL-TOKEN", properties.internalToken).retrieve().body(ByteArray::class.java))
        val configuration = engines.configuration(input)
        val mapping = configuration.modelInputConfig?.takeIf(String::isNotBlank)?.let { ObjectMapper().readTree(it) }
        val plan = evaluationConfig(configuration.evaluationConfig, mapping)
        val common = mapOf(
            "roundId" to input.roundId, "trainingRunConfigurationId" to input.trainingRunConfigurationId,
            "modelInputConfig" to mapping, "modelArtifactDigest" to input.modelArtifactDigest,
            "modelPlugin" to input.modelPlugin, "featureSchemaId" to input.featureSchemaId
        )
        val request = common + ("modelContent" to Base64.getEncoder().encodeToString(model))
        fun post(url: String, body: Any) = requireNotNull(
            client.post().uri(url).body(body).retrieve().body(JsonNode::class.java)
        )
        val result = if (plan.path("mode").asText() == "FEDERATED_VALIDATION") {
            val datasets = plan.required("validationDatasets")
            val reports = datasets.fieldNames().asSequence().map { id ->
                val endpoint = requireNotNull(endpoints.resolveConnectedEndpoint(UUID.fromString(id))) {
                    "Validation runtime $id is not connected"
                }
                val report = requireNotNull(client.post().uri(endpoint.trimEnd('/') + "/internal/evaluations/participant")
                    .header("X-MEDOL-INTERNAL-TOKEN", properties.internalToken)
                    .body(request + ("runtimeId" to id)).retrieve().body(JsonNode::class.java))
                require(report.required("runtimeId").textValue() == id) { "Unexpected evaluation runtime" }
                report
            }.toList()
            engines.withMerger(input) { endpoint ->
                post("$endpoint/evaluations/merge", common + mapOf(
                    "reports" to reports, "validationDatasets" to datasets,
                    "validationDatasetVersion" to plan.required("validationDatasetVersion")
                ))
            }
        } else {
            val validation = plan.get("validationDataset")?.let { request + ("validationDataset" to it) } ?: request
            engines.withEndpoint(input) { endpoint -> post("$endpoint/evaluations", validation) }
        }
        require(result.required("modelArtifactDigest").asText() == input.modelArtifactDigest.lowercase().removePrefix("sha256:"))
        plan.get("validationDataset")?.let {
            require(result.required("validationDatasetDigest") == it.required("sha256") &&
                result.required("validationDatasetVersion") == it.required("version")) { "Unexpected validation dataset" }
        }
        return evaluationResult(result, mapping?.get("taskType")?.asText())
    }
}

internal fun evaluationResult(result: JsonNode, expectedTask: String?): SubmitGlobalModelEvaluationResult.Succeeded {
    fun count(key: String): Long = result.required(key).let {
        require(it.isIntegralNumber && it.canConvertToLong() && it.longValue() >= 0) { "Invalid $key" }
        it.longValue()
    }
    val samples = Math.toIntExact(count("evaluatedSampleCount"))
    require(samples > 0)
    val task = result.get("taskType")?.asText() ?: "BINARY_CLASSIFICATION"
    require(expectedTask == null || expectedTask == task) { "Evaluation task differs from training" }
    val binary = task == "BINARY_CLASSIFICATION"
    fun binaryCount(key: String) = if (binary) Math.toIntExact(count(key)) else null
    val tp = binaryCount("truePositiveCount")
    val tn = binaryCount("trueNegativeCount")
    val fp = binaryCount("falsePositiveCount")
    val fn = binaryCount("falseNegativeCount")
    val (correct, total) = when (task) {
        "BINARY_CLASSIFICATION" -> {
            require(tp!!.toLong() + tn!! + fp!! + fn!! == samples.toLong())
            tp.toLong() + tn to samples.toLong()
        }
        "MULTICLASS_CLASSIFICATION", "MULTILABEL_CLASSIFICATION" -> count("correctSampleCount") to samples.toLong()
        "SEGMENTATION" -> count("correctPixelCount") to count("evaluatedPixelCount").also { require(it >= samples) }
        else -> error("Unsupported evaluation task: $task")
    }
    require(correct <= total)
    val accuracy = correct.toBigDecimal().divide(total.toBigDecimal(), java.math.MathContext.DECIMAL64)
    val metrics = mutableListOf(GlobalEvaluationMetric("ACCURACY", accuracy))
    result.get("metrics")?.let { values ->
        require(values.isObject)
        values.fields().forEach { (code, value) ->
            require(code.isNotBlank() && (value.isNull || value.isNumber))
            val score = value.takeUnless { it.isNull }?.decimalValue()
            require(score == null || score in java.math.BigDecimal.ZERO..java.math.BigDecimal.ONE)
            if (code != "ACCURACY") metrics.add(GlobalEvaluationMetric(code, score))
        }
    }
    return SubmitGlobalModelEvaluationResult.Succeeded(
                evaluationTaskType = task,
                evaluationMetrics = GlobalEvaluationMetrics(metrics),
                globalAccuracy = accuracy,
                globalFairnessScore = null,
                validationDatasetVersion = result.required("validationDatasetVersion").textValue().also { require(!it.isNullOrBlank()) },
                validationDatasetDigest = result.required("validationDatasetDigest").asText().also { require(it.matches(Regex("[0-9a-f]{64}"))) },
                evaluatedSampleCount = samples,
                truePositiveCount = tp, trueNegativeCount = tn, falsePositiveCount = fp, falseNegativeCount = fn
    )
}
