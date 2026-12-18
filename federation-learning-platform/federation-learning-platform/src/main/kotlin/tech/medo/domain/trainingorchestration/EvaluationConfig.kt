package tech.medo.domain.trainingorchestration

import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import java.util.UUID

private val mapper = ObjectMapper()
    .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)
    .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)

internal fun evaluationConfig(raw: String?, mapping: JsonNode?): JsonNode {
    if (raw.isNullOrBlank()) return mapper.createObjectNode().put("mode", "CENTRAL_VALIDATION")
    val config = mapper.readTree(raw)
    val gate = config.get("qualityGate")
    if (gate != null) {
        val allowed = when (mapping?.path("taskType")?.textValue()) {
            "BINARY_CLASSIFICATION" -> setOf("PRECISION", "RECALL", "SPECIFICITY", "F1", "BALANCED_ACCURACY")
            "MULTICLASS_CLASSIFICATION", "MULTILABEL_CLASSIFICATION" -> setOf("MACRO_F1", "MICRO_F1")
            "SEGMENTATION" -> setOf("DICE", "IOU")
            else -> emptySet()
        } + "ACCURACY"
        val metrics = gate.path("minimumMetrics")
        require(gate.isObject && gate.size() == 1 && metrics.isObject && metrics.size() > 0) {
            "qualityGate requires non-empty minimumMetrics"
        }
        metrics.fields().forEach { (code, limit) ->
            require(code in allowed && limit.isNumber && limit.decimalValue() in java.math.BigDecimal.ZERO..java.math.BigDecimal.ONE) {
                "Unsupported quality metric or threshold outside [0,1]: $code"
            }
        }
    }
    val extra = if (gate == null) 0 else 1
    when (config.path("mode").textValue()) {
        "CENTRAL_VALIDATION" -> {
            val pins = listOfNotNull(config.get("validationDataset"), config.get("testDataset"))
            require(config.size() == 1 + extra + pins.size) { "Unexpected central validation settings" }
            require(!config.has("testDataset") || config.has("validationDataset")) { "Pin validation before test" }
            for (pin in pins) {
                require(pin.size() == 3 && pin.path("id").textValue().orEmpty().matches(Regex("[a-zA-Z0-9_-]{1,128}")) &&
                    !pin.path("version").textValue().isNullOrBlank() && pin.path("sha256").textValue().orEmpty().matches(Regex("[a-f0-9]{64}"))) {
                    "Dataset requires id, version and SHA-256"
                }
            }
            require(pins.map { it.get("id") }.distinct().size == pins.size &&
                pins.map { it.get("sha256") }.distinct().size == pins.size) { "Test and validation sets must differ" }
        }
        "FEDERATED_VALIDATION" -> {
            require(!mapping?.path("taskType")?.textValue().isNullOrBlank()) { "Federated validation requires taskType" }
            val datasets = config.path("validationDatasets")
            require(config.size() == 3 + extra && !config.path("validationDatasetVersion").textValue().isNullOrBlank())
            require(datasets.isObject && datasets.size() > 0) { "Pin validation datasets by runtime ID" }
            val digests = mutableSetOf<String>()
            datasets.fields().forEach { (runtime, dataset) ->
                require(UUID.fromString(runtime).toString() == runtime) { "Invalid validation runtime ID" }
                require(dataset.size() == 2 && !dataset.path("version").textValue().isNullOrBlank())
                val digest = dataset.path("sha256").textValue().orEmpty()
                require(digest.matches(Regex("[0-9a-f]{64}")) && digests.add(digest)) {
                    "Each validation dataset requires a distinct SHA-256"
                }
            }
        }
        else -> error("Unknown validation mode")
    }
    return config
}

internal fun validatedEvaluationConfig(raw: String?, mapping: String?): String =
    evaluationConfig(raw, mapping?.takeIf { it.isNotBlank() }?.let { mapper.readTree(it) }).toString()
