package tech.medo.domain.trainingorchestration

import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.networknt.schema.JsonSchema
import com.networknt.schema.JsonSchemaFactory
import com.networknt.schema.SpecVersion
import java.util.concurrent.ConcurrentHashMap
import org.springframework.stereotype.Component
import tech.medo.datasetgovernance.featureschemacatalog.FeatureSchemaCatalogReadModelRepository
import java.util.UUID

@Component
class ModelInputConfigs(private val schemas: FeatureSchemaCatalogReadModelRepository, mapper: ObjectMapper) {
    private val reader = mapper.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
        .with(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)

    private val factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7)
    private val validators = ConcurrentHashMap<JsonNode, JsonSchema>()

    fun validate(raw: String?, plugin: String?, schemaId: UUID, lossFunction: String? = null): String? {
        val layout = inputLayout(plugin)
        if (raw.isNullOrBlank()) {
            require(layout == null || layout.path("optional").asBoolean()) { "$plugin requires an input mapping." }
            return null
        }
        requireNotNull(layout) { "$plugin does not support a model input configuration." }
        val config = try {
            reader.readTree(raw)
        } catch (e: com.fasterxml.jackson.core.JsonProcessingException) {
            throw IllegalArgumentException("Model input configuration must be valid JSON.", e)
        }
        val validator = validators.computeIfAbsent(layout.required("schema")) { factory.getSchema(it) }
        val errors = validator.validate(config)
        require(errors.isEmpty()) { errors.joinToString("; ", limit = 5) { it.message } }
        config.get("taskType")?.asText()?.let { task ->
            val expected = requireNotNull(taskLoss(plugin, task)) { "Unsupported task $task for $plugin" }
            require(lossFunction == expected) { "$plugin requires $expected for $task." }
        }
        validateRules(config, layout.required("rules"), schemaId)
        return config.toString()
    }

    private fun validateRules(config: JsonNode, rules: JsonNode, schemaId: UUID) {
        fun names(node: JsonNode): List<String> =
            if (node.isArray) node.flatMap { names(it) } else listOf(node.asText())

        fun fields(keys: JsonNode) = keys.flatMap { names(config.required(it.asText())) }

        val distinct = fields(rules.path("distinct"))
        config.get("preprocessing")?.let { preprocessing ->
            val width = rules.required("normalizationAxes").sumOf { config.required(it.asText()).size() }
            for (key in listOf("mean", "std")) {
                val vector = preprocessing.required(key)
                require(vector.size() == width && vector.all { it.asDouble().isFinite() && (key != "std" || it.asDouble() > 0) }) {
                    "Invalid preprocessing.$key: expected $width finite values and positive standard deviations."
                }
            }
        }
        require(distinct.size == distinct.toSet().size) { "Input fields and labels must be distinct." }
        for (key in rules.path("equalLengths")) {
            val rows = config.required(key.asText())
            require(rows.all { it.size() == rows[0].size() }) { "$key must have equal lengths." }
        }
        rules.path("exactKeys").fields().forEach { (key, sources) ->
            require(config.required(key).fieldNames().asSequence().toSet() == fields(sources).toSet()) {
                "$key must contain exactly the selected fields."
            }
        }
        rules.path("subsetKeys").fields().forEach { (key, sources) ->
            val allowed = fields(sources).toSet()
            require(config.path(key).fieldNames().asSequence().all { it in allowed }) { "Unknown field in $key." }
        }
        rules.get("grid")?.let { grid ->
            val hours = config.required(grid.required("window").asText()).asInt()
            val width = config.required(grid.required("width").asText()).asInt()
            require(width > 0 && hours % width == 0 && hours / width <= grid.required("maxBins").asInt()) {
                "Invalid time grid."
            }
        }

        if (!rules.has("features") && !rules.has("labels")) return
        val schema = requireNotNull(schemas.findProjectionById(schemaId)) { "Feature schema not found: $schemaId" }
        val features = schema.features.filterNot { it.isIdentifier }.associateBy { it.featureName }
        rules.path("features").fields().forEach { (key, types) ->
            val allowed = types.map { it.asText() }.toSet()
            for (name in names(config.required(key))) {
                require(features[name]?.dataType in allowed) { "Invalid feature '$name' in $key. Expected $allowed." }
            }
        }
        rules.path("labels").fields().forEach { (key, cardinality) ->
            val label = config.required(key).asText()
            val count = if (cardinality.isTextual) config.required(cardinality.asText()).asInt() else cardinality.asInt()
            require(schema.labels.any { it.labelName == label && it.cardinality == count }) {
                "Invalid label '$label'. Expected cardinality $count."
            }
        }
    }
}
