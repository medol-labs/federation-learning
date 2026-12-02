package tech.medo.domain.trainingorchestration

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper

private val contracts by lazy {
    val resource = checkNotNull(object {}.javaClass.getResourceAsStream("/runtime-plugin-contracts.json"))
    resource.use { ObjectMapper().readTree(it) }
}

private fun contract(section: String, code: String?): JsonNode? =
    contracts.path(section).firstOrNull { p -> p.path("code").asText() == code || p.path("aliases").any { it.asText() == code } }

internal fun hasParticipantAggregates(algorithm: String?) =
    contract("algorithms", algorithm)?.path("participantCheckpoints")?.asBoolean() == true

internal fun validatePluginCombination(algorithm: String?, format: String?, secure: Boolean?, mode: String?, modelPlugin: String?) {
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
