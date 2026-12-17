package tech.medo.domain.trainingorchestration

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper

private val contracts by lazy {
    val resource = checkNotNull(object {}.javaClass.getResourceAsStream("/runtime-plugin-contracts.json"))
    resource.use { ObjectMapper().readTree(it) }
}

private fun contract(section: String, code: String?): JsonNode? =
    contracts.path(section).firstOrNull { p -> p.path("code").asText() == code || p.path("aliases").any { it.asText() == code } }

internal fun validateTrainingParameters(epochs: Int, batch: Int, rate: java.math.BigDecimal, clip: java.math.BigDecimal?) {
    require(epochs > 0 && batch > 0 && rate.signum() > 0) { "Epochs, batch size and learning rate must be positive." }
    require(clip == null || clip.signum() > 0) { "Gradient clipping norm must be positive." }
}

internal fun validateTrainingOptions(modelPlugin: String?, optimizer: String?, lossFunction: String?) {
    val model = contract("models", modelPlugin) ?: return
    for ((field, selected) in listOf("optimizer" to optimizer, "lossFunction" to lossFunction)) {
        val required = model.get(field)?.asText() ?: continue
        require(selected == required) { "$modelPlugin requires $field=$required; received $selected." }
    }
}

internal fun taskLoss(plugin: String?, task: String): String? =
    contract("models", plugin)?.path("taskLosses")?.get(task)?.asText()

internal fun inputLayout(plugin: String?): JsonNode? {
    val name = contract("models", plugin)?.get("inputLayout")?.asText() ?: return null
    return checkNotNull(contracts.path("inputLayouts").get(name)) { "Missing input contract: $name" }
}

internal fun hasParticipantAggregates(algorithm: String?) =
    contract("algorithms", algorithm)?.path("participantCheckpoints")?.asBoolean() == true

internal fun validatePluginCombination(algorithm: String?, format: String?, secure: Boolean?, mode: String?, modelPlugin: String?, paillierEnabled: Boolean = false) {
    require(secure != true || (paillierEnabled && algorithm == "FED_AVG_PYTORCH_STATE_DICT" &&
        format == "PYTORCH_STATE_DICT" && (mode == null || mode == "GLOBAL_ONLY"))) {
        "Secure training requires enabled Paillier custody and floating-point PyTorch FedAvg without personalization."
    }
    val aggregation = contract("algorithms", algorithm) ?: return // Other platform-side aggregation implementations
    val model = requireNotNull(contract("models", modelPlugin)) { "Unknown runtime model plugin: $modelPlugin" }
    require(aggregation.path("formats").any { it.asText() == format } && model.path("formats").any { it.asText() == format }) {
        "$modelPlugin and $algorithm do not support the selected format $format."
    }
    val missing = aggregation.path("requires").map { it.asText() } - model.path("provides").map { it.asText() }.toSet()
    require(missing.isEmpty()) { "$modelPlugin lacks capabilities required by $algorithm: ${missing.joinToString()}" }
    require(!aggregation.path("requires").any { it.asText() == "phasedTraining" }) {
        "$algorithm needs phased training, which the platform execution plan cannot dispatch yet."
    }
    validateParticipantAggregation(algorithm, format, secure, mode)
}

internal fun validateParticipantAggregation(algorithm: String?, format: String?, secure: Boolean?, mode: String?) {
    if (!hasParticipantAggregates(algorithm)) return
    require(contract("algorithms", algorithm)!!.path("formats").any { it.asText() == format }) {
        "$algorithm does not accept $format updates."
    }
    require(secure == false && (mode == null || mode == "GLOBAL_ONLY")) {
        "$algorithm exposes individual model updates to the aggregator; select plaintext and disable local adaptation."
    }
}
