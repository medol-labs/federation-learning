package tech.medo.infrastructure.secondary.runtimeagentoperations.dataset

import com.fasterxml.jackson.core.JsonParser
import com.fasterxml.jackson.core.JsonToken
import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.HexFormat

internal data class StructuredProfile(
    val samples: Int,
    val width: Int,
    val features: Set<String>,
    val label: String,
    val cardinality: Int,
    val spatialDimensions: Int? = null,
    val nodesKey: String? = null,
)

internal object StructuredDatasetInspector {
    private val mapper = ObjectMapper().enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)

    fun inspect(path: Path, format: RuntimeDatasetFormat): StructuredProfile {
        require(Files.isRegularFile(path) && Files.isReadable(path)) { "Dataset is not a readable file: $path" }
        val sidecar = path.resolveSibling("${path.fileName}.schema.json")
        val metadata = if (Files.exists(sidecar)) {
            require(Files.size(sidecar) <= 65536) { "Oversized dataset schema" }
            val tree: JsonNode? = mapper.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .readTree(Files.readString(sidecar))
            requireNotNull(tree?.takeIf { it.isObject }) { "Expected a dataset schema object" }
        } else null
        return when (format) {
            RuntimeDatasetFormat.GRAPH_JSON -> graph(path, metadata)
            RuntimeDatasetFormat.TENSOR_DATASET -> tensor(path, requireNotNull(metadata) { "Missing tensor summary: $sidecar" })
            else -> error("Unsupported structured dataset format: $format")
        }
    }

    private fun tensor(path: Path, meta: JsonNode): StructuredProfile {
        require(meta.path("format").asText() == "tensor-dataset-v1") { "Invalid tensor summary format" }
        val image = meta.path("imageKey").textValue()
        val mask = meta.path("maskKey").textValue()
        require(!image.isNullOrBlank() && !mask.isNullOrBlank() && image != mask) { "Invalid tensor keys" }
        val shape = meta.required("imageShape")
        val masks = meta.required("maskShape")
        require(shape.isArray && shape.size() in 4..5 && shape.all { it.isInt && it.intValue() > 0 } &&
            masks.isArray && masks.toList() == listOf(shape[0]) + shape.drop(2) &&
            meta.path("binaryMasks").booleanValue() && meta.path("finiteImages").booleanValue()) {
            "Invalid image shape, mask dimensions or tensor values"
        }
        val digest = MessageDigest.getInstance("SHA-256")
        DigestInputStream(Files.newInputStream(path), digest).use { it.transferTo(OutputStream.nullOutputStream()) }
        require(HexFormat.of().formatHex(digest.digest()) == meta.path("sha256").textValue()) {
            "Tensor file changed; regenerate the dataset summary"
        }
        return StructuredProfile(shape[0].intValue(), shape[1].intValue(), setOf(image), mask, 2, shape.size() - 2)
    }

    private fun graph(path: Path, meta: JsonNode?): StructuredProfile {
        val x = meta?.get("nodesKey")?.textValue() ?: "x"
        val adj = meta?.get("adjacencyKey")?.textValue() ?: "adj"
        val y = meta?.get("labelsKey")?.textValue() ?: "y"
        val keys = setOf(x, adj, y)
        require(keys.size == 3 && keys.none { it.isBlank() }) { "Graph keys must be distinct" }
        val sizes = mutableListOf<Int>()
        val adjacency = mutableListOf<Int>()
        var labels = 0
        var width = 0
        var classes = 0
        // Each array contains all graphs. Keep only the dimensions, not the dense matrices.
        mapper.factory.createParser(path.toFile()).use { parser ->
            require(parser.nextToken() == JsonToken.START_OBJECT) { "Expected a graph JSON object" }
            while (parser.nextToken() == JsonToken.FIELD_NAME) {
                val key = parser.currentName()
                parser.nextToken()
                if (key !in keys) {
                    parser.skipChildren()
                    continue
                }
                require(parser.currentToken() == JsonToken.START_ARRAY) { "Expected an array for $key" }
                while (parser.nextToken() != JsonToken.END_ARRAY) {
                    if (key == y) {
                        val count = parser.vector(binary = true)
                        if (labels++ == 0) classes = count
                        require(count == classes && count >= 2) { "Expected equal-width graph label vectors" }
                    } else {
                        require(parser.currentToken() == JsonToken.START_ARRAY) { "Expected matrix for $key" }
                        var rows = 0
                        var columns = 0
                        while (parser.nextToken() != JsonToken.END_ARRAY) {
                            val count = parser.vector(binary = false)
                            if (rows++ == 0) columns = count
                            require(count == columns) { "Inconsistent row width for $key" }
                        }
                        require(rows > 0) { "Empty graph matrix" }
                        if (key == x) {
                            if (sizes.isEmpty()) width = columns
                            require(columns == width) { "Inconsistent node feature count" }
                            sizes.add(rows)
                        } else {
                            require(rows == columns) { "Expected square adjacency matrices" }
                            adjacency.add(rows)
                        }
                    }
                }
            }
            require(parser.currentToken() == JsonToken.END_OBJECT && parser.nextToken() == null) { "Invalid graph JSON" }
        }
        require(labels > 0 && sizes.size == labels && sizes == adjacency) {
            "Graph counts or dimensions differ for $x, $adj and $y"
        }
        return StructuredProfile(labels, width, setOf(x, adj), y, classes, nodesKey = x)
    }

    private fun JsonParser.vector(binary: Boolean): Int {
        require(currentToken() == JsonToken.START_ARRAY) { "Expected numeric vector" }
        var count = 0
        while (nextToken() != JsonToken.END_ARRAY) {
            require(currentToken().isNumeric && doubleValue.isFinite()) { "Expected finite graph values" }
            if (binary) require(doubleValue == 0.0 || doubleValue == 1.0) { "Expected binary graph labels" }
            count++
        }
        require(count > 0) { "Empty graph vector" }
        return count
    }
}
