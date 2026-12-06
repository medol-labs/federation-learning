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
            require(plugin !in setOf("PYTORCH_LSTM_CLASSIFIER", "PYTORCH_GRU_CLASSIFIER")) { "$plugin requires an input mapping." }
            return null
        }
        require(inputLayout(plugin) == "sequence-classifier-v1") { "$plugin does not support a model input configuration." }
        val config = try { reader.readTree(raw) } catch (e: com.fasterxml.jackson.core.JsonProcessingException) {
            throw IllegalArgumentException("Model input configuration must be valid JSON.", e)
        }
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
}
