package tech.medo.domain.trainingorchestration

import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Component
import tech.medo.datasetgovernance.featureschemacatalog.FeatureSchemaCatalogReadModelRepository
import java.util.UUID

@Component
class ModelInputConfigs(private val schemas: FeatureSchemaCatalogReadModelRepository, mapper: ObjectMapper) {
    private val reader = mapper.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
        .with(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)

    fun validate(raw: String?, plugin: String?, schemaId: UUID): String? {
        if (raw.isNullOrBlank()) {
            require(inputLayout(plugin) == null || plugin in setOf("PYTORCH_AKI_LSTM", "PYTORCH_AKI_GRU")) { "$plugin requires an input mapping." }
            return null
        }
        val layout = inputLayout(plugin)
        val config = try { reader.readTree(raw) } catch (e: com.fasterxml.jackson.core.JsonProcessingException) {
            throw IllegalArgumentException("Model input configuration must be valid JSON.", e)
        }
        if (layout == "event-sequence-v1" || layout == "time-grid-v1") {
            validateEvents(config, schemaId, layout == "time-grid-v1")
            return config.toString()
        }
        require(layout == "sequence-classifier-v1") { "$plugin does not support a model input configuration." }
        require(config.isObject && config.fieldNames().asSequence().toSet() == setOf("channels", "staticFields", "label")) {
            "Expected channels, staticFields and label."
        }
        val channels = config.path("channels")
        require(channels.isArray && channels.size() > 0 && channels.all { it.isArray && it.size() > 0 && it.size() == channels[0].size() }) {
            "Select nonempty ordered channels with equal numbers of time steps."
        }
        if (plugin in setOf("PYTORCH_AKI_LSTM", "PYTORCH_AKI_GRU")) {
            require(channels.size() == 4 && channels[0].size() == 6) { "Legacy AKI mapping requires four channels of six steps." }
        }
        val static = config.path("staticFields")
        require(static.isArray) { "staticFields must be an ordered list (possibly empty)." }
        val schema = requireNotNull(schemas.findProjectionById(schemaId)) { "Feature schema not found: $schemaId" }
        val fields = channels.flatMap { it.toList() } + static.toList()
        val names = fields.map { it.asText() }
        val allowed = schema.features.filter { !it.isIdentifier && it.dataType in setOf("INTEGER", "DECIMAL") }
            .map { it.featureName }.toSet()
        require(fields.all { it.isTextual } && names.distinct().size == names.size) {
            "Input fields must be distinct column names."
        }
        require(names.all { it in allowed }) {
            "Unknown, nonnumeric or identifier features: ${names.filterNot { it in allowed }.joinToString()}"
        }
        val label = config.path("label")
        require(label.isTextual && label.asText() !in names && schema.labels.any { it.labelName == label.asText() && it.cardinality == 2 }) {
            "Select a binary label from the feature schema."
        }
        return config.toString()
    }

    private fun validateEvents(c: com.fasterxml.jackson.databind.JsonNode, id: UUID, grid: Boolean) {
        val allowed = setOf("eventsField", "variables", "staticFields", "label", "lookbackHours", "stats", "positiveWeight") +
            (if (grid) "binHours" else "categories")
        require(c.isObject && c.fieldNames().asSequence().all { it in allowed }) { "Unexpected event configuration field." }
        fun names(key: String): List<String> {
            val list = c.path(key)
            require(list.isArray && list.all { it.isTextual && it.asText().isNotBlank() }) { "Invalid $key." }
            return list.map { it.asText() }
        }
        val variables = names("variables")
        val static = names("staticFields")
        val fields = variables + static
        val events = c.path("eventsField").textValue()
        val label = c.path("label").textValue()
        require(variables.isNotEmpty() && (fields + listOf(events, label)).distinct().size == fields.size + 2) {
            "Event variables, static fields, event column and label must be distinct."
        }
        val schema = requireNotNull(schemas.findProjectionById(id)) { "Feature schema not found." }
        val features = schema.features.filterNot { it.isIdentifier }.associateBy { it.featureName }
        require(features[events]?.dataType in setOf("STRING", "TEXT") &&
            static.all { features[it]?.dataType in setOf("INTEGER", "DECIMAL") } &&
            schema.labels.any { it.labelName == label && it.cardinality == 2 }) { "Invalid event schema or binary label." }
        val hours = c.path("lookbackHours")
        require(hours.isInt && hours.asInt() > 0) { "Expected positive lookbackHours." }
        if (grid) {
            val width = c.path("binHours")
            require(width.isInt && width.asInt() > 0 && hours.asInt() % width.asInt() == 0 &&
                hours.asInt() / width.asInt() <= 2000) { "Invalid time grid." }
        }
        val stats = c.path("stats")
        require(stats.isObject && stats.fieldNames().asSequence().toSet() == fields.toSet() &&
            stats.all { pair -> pair.isArray && pair.size() == 2 && pair.all { it.isNumber && it.asDouble().isFinite() } &&
                pair[1].asDouble() > 0 }) { "Expected [mean, positive standard deviation] for each variable and static field." }
        c.get("positiveWeight")?.let { require(it.isNumber && it.asDouble().isFinite() && it.asDouble() > 0) }
        c.get("categories")?.let { cats ->
            require(cats.isObject && cats.fieldNames().asSequence().all { it in variables } &&
                cats.all { list -> list.isArray && list.all { it.isTextual && it.asText().isNotBlank() } &&
                    list.distinct().size == list.size() }) { "Invalid category vocabulary." }
        }
    }
}
