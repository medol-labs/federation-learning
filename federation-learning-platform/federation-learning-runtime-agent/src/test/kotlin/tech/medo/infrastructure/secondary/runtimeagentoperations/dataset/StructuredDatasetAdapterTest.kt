package tech.medo.infrastructure.secondary.runtimeagentoperations.dataset

import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.HexFormat
import java.util.UUID
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.mockito.Mockito.*
import tech.medo.infrastructure.secondary.runtimeagentoperations.agentdatasetaccessvalidation.validateagentdatasetaccess.CsvFileValidateAgentDatasetAccessAdapter
import tech.medo.infrastructure.secondary.runtimeagentoperations.agentdatasetprofile.profileagentdataset.CsvFileProfileAgentDatasetAdapter
import tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.validatedatasetcontract.CsvFileValidateDatasetContractAdapter
import tech.medo.runtimeagentoperations.datasetcapability.*
import tech.medo.runtimeagentoperations.domain.types.FeatureDefinition
import tech.medo.runtimeagentoperations.domain.types.LabelDefinition
import tech.medo.runtimeagentoperations.profileagentdataset.*
import tech.medo.runtimeagentoperations.validateagentdatasetaccess.*
import tech.medo.runtimeagentoperations.validatedatasetcontract.*

class StructuredDatasetAdapterTest {
    @TempDir lateinit var root: Path
    private val id = UUID.randomUUID()
    private val schema = UUID.randomUUID()
    private val binding = UUID.randomUUID()
    private val datasets = mock(DatasetCapabilityReadModelRepository::class.java)
    private val profile = ProfileAgentDatasetInput(id, binding, id, id, null, schema, null, null, "data", id, null)
    private val contract = ValidateDatasetContractInput(id, id, schema)

    private fun access(path: Path, format: String) = ValidateAgentDatasetAccessInput(
        id, binding, id, id, null, schema, null, null, "data", id, null, path.toString(), format,
    )

    private fun source(path: Path, format: String, label: String, vararg columns: String): RuntimeDatasetBindingLookup {
        val snapshot = DatasetCapabilityReadModelProjection().apply {
            datasetId = id
            featureSchemaId = schema
            features = columns.map { FeatureDefinition(it, "STRING", true, false, null, emptyList(), null, false, false, null, emptyList()) }
            labels = listOf(LabelDefinition(label, "INTEGER", 2, emptyList(), false, null, emptyList(), null))
        }
        `when`(datasets.findById(id)).thenReturn(snapshot.toReadModel())
        return RuntimeDatasetBindingLookup { datasetId, requested, selected ->
            if (requested.matches(format) && datasetId == id && (selected == null || selected == binding))
                RuntimeDatasetBindingMatch(path.toString()) else null
        }
    }

    @Test fun tsvUsesDeclaredLabelAndQuotedTabs() {
        val path = Files.writeString(root.resolve("table"), "text\ttarget\n\"a\tb\"\t1\nc\t0\n")
        val repo = source(path, "TSV", "target", "text")
        val check = CsvFileValidateAgentDatasetAccessAdapter()
        assertTrue(check.execute(access(path, "TSV")) is ValidateAgentDatasetAccessResult.Succeeded)
        val stats = CsvFileProfileAgentDatasetAdapter(repo, CsvDatasetProperties(), datasets = datasets)
            .execute(profile) as ProfileAgentDatasetResult.Succeeded
        assertEquals(2, stats.sampleCount)
        assertEquals(true, stats.labelCompatible)
        val validator = CsvFileValidateDatasetContractAdapter(repo, datasets)
        assertTrue(validator.execute(contract) is ValidateDatasetContractResult.Succeeded)
        Files.writeString(path, "text,target\na,1\n")
        assertTrue(check.execute(access(path, "TSV")) is ValidateAgentDatasetAccessResult.Rejected)
    }

    @Test fun checksGraphShapesLabelsAndSchema() {
        val json = """{"x":[[[1,2],[3,4]]],"adj":[[[0,1],[1,0]]],"y":[[1,0]]}"""
        val path = Files.writeString(root.resolve("graph.json"), json)
        val adapter = StructuredDatasetAdapter(source(path, "GRAPH_JSON", "y", "x", "adj"), datasets)
        assertTrue(adapter.execute(access(path, "GRAPH_JSON")) is ValidateAgentDatasetAccessResult.Succeeded)
        val stats = adapter.execute(profile) as ProfileAgentDatasetResult.Succeeded
        assertEquals(1, stats.sampleCount)
        assertEquals(2, stats.featureCount)
        assertTrue(adapter.execute(contract) is ValidateDatasetContractResult.Succeeded)
        source(path, "GRAPH_JSON", "other", "x", "adj")
        assertFalse((adapter.execute(contract) as ValidateDatasetContractResult.Rejected).labelCompatible)
        for (bad in listOf(json.replace("[[0,1],[1,0]]", "[[1]]"), json.replace("[[1,0]]", "[[2,0]]"))) {
            Files.writeString(path, bad)
            assertTrue(adapter.execute(profile) is ProfileAgentDatasetResult.Rejected)
        }
    }

    @Test fun verifiesTensorSummaryAgainstFile() {
        val path = Files.writeString(root.resolve("batch.pt"), "fixture")
        val adapter = StructuredDatasetAdapter(source(path, "TENSOR_DATASET", "masks", "images"), datasets)
        val request = access(path, "TENSOR_DATASET")
        assertTrue(adapter.execute(request) is ValidateAgentDatasetAccessResult.Rejected)
        val hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path)))
        Files.writeString(root.resolve("batch.pt.schema.json"), """
            {"format":"tensor-dataset-v1","sha256":"$hash","imageKey":"images","maskKey":"masks",
             "imageShape":[4,3,64,64],"maskShape":[4,64,64],"binaryMasks":true,"finiteImages":true}
        """)
        assertTrue(adapter.execute(request) is ValidateAgentDatasetAccessResult.Succeeded)
        assertEquals(4, (adapter.execute(profile) as ProfileAgentDatasetResult.Succeeded).sampleCount)
        assertTrue(adapter.execute(contract) is ValidateDatasetContractResult.Succeeded)
        Files.writeString(path, "changed")
        assertTrue(adapter.execute(request) is ValidateAgentDatasetAccessResult.Rejected)
    }
}
