package tech.medo.domain.trainingorchestration

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import tech.medo.datasetgovernance.domain.types.FeatureDefinition
import tech.medo.datasetgovernance.domain.types.LabelDefinition
import tech.medo.datasetgovernance.featureschemacatalog.FeatureSchemaCatalogReadModelProjection
import tech.medo.datasetgovernance.featureschemacatalog.FeatureSchemaCatalogReadModelRepository
import java.util.UUID

class ModelInputConfigsTest {
    private val schemas = mock(FeatureSchemaCatalogReadModelRepository::class.java)
    private val mapper = ObjectMapper()
    private val validator = ModelInputConfigs(schemas, mapper)
    private val id = UUID.randomUUID()
    private val plugin = "PYTORCH_LSTM_CLASSIFIER"

    @Test
    fun validatesEventLayouts() {
        `when`(schemas.findProjectionById(id)).thenReturn(FeatureSchemaCatalogReadModelProjection().apply {
            features = listOf(FeatureDefinition("events", "STRING", true, false, null, emptyList(), null, false, false, null, emptyList()))
            labels = listOf(LabelDefinition("y", "INTEGER", 2, listOf("0", "1"), false, null, emptyList(), null))
        })
        val raw = """{"eventsField":"events","staticFields":[],"variables":["a"],"stats":{"a":[0,1]},"lookbackHours":12,"label":"y"}"""
        assertEquals(raw, validator.validate(raw, "PYTORCH_EVENT_GRU_CLASSIFIER", id))
        val grid = raw.dropLast(1) + ""","binHours":6}"""
        assertEquals(grid, validator.validate(grid, "PYTORCH_GRUD_CLASSIFIER", id))
        assertThrows(IllegalArgumentException::class.java) { validator.validate(raw, "PYTORCH_GRUD_CLASSIFIER", id) }
    }

    @Test
    fun validatesSchemaReferencesAndKeepsChannelOrder() {
        val channels = (0..1).map { c -> (0..2).map { t -> "local_${c}_$t" } }
        val spec = mapper.writeValueAsString(mapOf("channels" to channels, "staticFields" to listOf("age"), "label" to "y"))
        `when`(schemas.findProjectionById(id)).thenReturn(FeatureSchemaCatalogReadModelProjection().apply {
            features = (channels.flatten() + "age").map {
                FeatureDefinition(it, "DECIMAL", true, false, null, emptyList(), null, false, false, null, emptyList())
            }
            labels = listOf(LabelDefinition("y", "INTEGER", 2, listOf("0", "1"), false, null, emptyList(), null))
        })
        assertEquals(spec, validator.validate(spec, plugin, id))
        assertThrows(IllegalArgumentException::class.java) { validator.validate(spec.replace("age", "missing"), plugin, id) }
        assertThrows(IllegalArgumentException::class.java) { validator.validate(spec, "unmapped", id) }
        assertThrows(IllegalArgumentException::class.java) { validator.validate("not JSON", plugin, id) }
        assertNull(validator.validate(null, "unmapped", id))
    }
}
