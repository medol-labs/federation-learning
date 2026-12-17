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
    fun validatesExportedExamplesForRegisteredPluginsAndAliases() {
        val contracts = javaClass.getResourceAsStream("/runtime-plugin-contracts.json")!!.use { mapper.readTree(it) }
        `when`(schemas.findProjectionById(id)).thenReturn(FeatureSchemaCatalogReadModelProjection().apply {
            val signals = (0..9).flatMap { i -> (0..11).map { j -> "signal_${i}_$j" } }
            features = (signals + listOf("value_0", "value_1", "value_2", "interval_0", "interval_1", "interval_2", "age", "events", "text")).map {
                FeatureDefinition(it, if (it in setOf("events", "text")) "STRING" else "DECIMAL", true, false, null, emptyList(), null, false, false, null, emptyList())
            }
            labels = listOf(LabelDefinition("y", "INTEGER", 2, listOf("0", "1"), false, null, emptyList(), null),
                LabelDefinition("target", "INTEGER", 3, listOf("0", "1", "2"), false, null, emptyList(), null))
        })
        val models = contracts["models"].filter { it.has("inputLayout") }
        assertTrue(models.isNotEmpty())
        for (model in models) {
            val example = contracts["inputLayouts"][model["inputLayout"].asText()]["example"].toString()
            for (code in listOf(model["code"].asText()) + model["aliases"].map { it.asText() }) {
                val task = mapper.readTree(example)["taskType"].asText()
                val loss = model["taskLosses"].required(task).asText()
                assertEquals(example, validator.validate(example, code, id, loss))
                assertThrows(IllegalArgumentException::class.java) { validator.validate(example, code, id, "INVALID") }
                if (contracts["inputLayouts"][model["inputLayout"].asText()].path("optional").asBoolean()) {
                    assertNull(validator.validate(null, code, id))
                } else {
                    assertThrows(IllegalArgumentException::class.java) { validator.validate(null, code, id) }
                }
            }
        }
    }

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
        for (invalid in listOf(grid.replace(":6}", ":5}"), grid.replace(":12,", ":12006,"),
            grid.replace("[0,1]", "[0,0]"), grid.replace("\"a\":", "\"b\":"),
            grid.replace("binHours", "categories"))) {
            assertThrows(IllegalArgumentException::class.java) { validator.validate(invalid, "PYTORCH_GRUD_CLASSIFIER", id) }
        }
        val unknownCategory = raw.dropLast(1) + ""","categories":{"b":["positive"]}}"""
        assertThrows(IllegalArgumentException::class.java) { validator.validate(unknownCategory, "PYTORCH_EVENT_GRU_CLASSIFIER", id) }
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
        val fixed = spec.dropLast(1) + ""","preprocessing":{"method":"STANDARDIZE_V1","missing":"MASK","mean":[1,2,3],"std":[1,1,2]}}"""
        assertEquals(fixed, validator.validate(fixed, plugin, id))
        for (bad in listOf(fixed.replace("1,2,3", "1,2"), fixed.replace("1,1,2", "1,1,0"), fixed.replace("MASK", "MEAN"))) {
            assertThrows(IllegalArgumentException::class.java) { validator.validate(bad, plugin, id) }
        }
        assertThrows(IllegalArgumentException::class.java) { validator.validate(spec.replace(",\"local_1_2\"", ""), plugin, id) }
        assertThrows(IllegalArgumentException::class.java) { validator.validate(spec.replace("age", "local_0_0"), plugin, id) }
        assertThrows(IllegalArgumentException::class.java) { validator.validate(spec.replace("age", "missing"), plugin, id) }
        assertThrows(IllegalArgumentException::class.java) { validator.validate(spec, "unmapped", id) }
        assertThrows(IllegalArgumentException::class.java) { validator.validate("not JSON", plugin, id) }
        assertNull(validator.validate(null, "unmapped", id))
    }
}
