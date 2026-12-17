package tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.acceptexecutionplan

import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.networknt.schema.JsonSchemaFactory
import com.networknt.schema.SpecVersion
import org.springframework.stereotype.Component
import tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.*
import tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.startroundexecution.*
import tech.medo.runtimeagentoperations.acceptexecutionplan.AcceptExecutionPlanInput
import tech.medo.runtimeagentoperations.datasetcapability.DatasetCapabilityReadModelRepository
import java.nio.file.Files
import java.nio.file.Path

@Component
class ExecutionPlanPreflight(
    private val parameters: PlatformTrainingParametersClient,
    private val datasets: DatasetCapabilityReadModelRepository,
    private val properties: LocalRuntimeEngineProperties,
) {
    private val mapper = ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
        .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)
    private val registry = checkNotNull(javaClass.getResourceAsStream("/runtime-plugin-contracts.json"))
        .use { mapper.readTree(it) }
    private val validators = registry.required("inputLayouts").fields().asSequence().associate { (name, layout) ->
        name to JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7).getSchema(layout.required("schema"))
    }

    private fun JsonNode.containsCode(code: String?) = any { it.asText() == code }

    private fun plugin(section: String, code: String?): JsonNode =
        requireNotNull(registry.required(section).firstOrNull {
            it.path("code").asText() == code || it.path("aliases").containsCode(code)
        }) { "Unknown $section plugin: $code" }

    internal fun datasetPath(filePath: String): Path =
        resolveRuntimeDatasetPath(filePath, properties.datasetHostRoot, properties.datasetContainerRoot)

    internal fun validate(plan: AcceptExecutionPlanInput, format: RuntimeDatasetFormat, path: Path) {
        val model = plugin("models", plan.baseModelPlugin)
        val profile = plan.runtimeEnginePluginProfile.trim().lowercase()
        val canonical = registry.path("profileAliases").path(profile).asText(profile)
        require(model.path("profiles").containsCode(canonical)) { "Engine profile $profile does not include ${plan.baseModelPlugin}" }
        val layout = model.required("inputLayout").asText()
        val contract = registry.required("inputLayouts").required(layout)
        require(contract.required("datasetFormats").containsCode(format.name)) { "${plan.baseModelPlugin} cannot train on $format" }
        val spec = parse(plan.modelInputConfig)
        if (spec == null) {
            require(contract.path("optional").asBoolean()) { "$layout requires modelInputConfig" }
        } else {
            val errors = validators.getValue(layout).validate(spec)
            require(errors.isEmpty()) { "Invalid modelInputConfig: ${errors.first().message}" }
        }
        val training = parameters.get(plan.trainingRunConfigurationId)
        training.optimizer?.let { selected ->
            model.get("optimizer")?.let { require(it.asText() == selected) { "Unsupported optimizer $selected" } }
        }
        training.lossFunction?.let { selected ->
            val expected = spec?.get("taskType")?.let { model.path("taskLosses").get(it.asText()) } ?: model.get("lossFunction")
            require(expected == null || selected == expected.asText()) { "Unsupported loss function $selected" }
        }
        if (training.initialModelPlugin != null) {
            require(plugin("models", training.initialModelPlugin) == model) { "Execution plan model differs from training configuration" }
        }
        require(parse(training.modelInputConfig) == spec) { "Input mapping differs from training configuration" }
        val algorithm = plugin("algorithms", training.aggregationAlgorithm)
        val weights = plan.baseModelFormat.uppercase()
        require(model.path("formats").containsCode(weights) && algorithm.path("formats").containsCode(weights)) {
            "${plan.baseModelPlugin} and ${training.aggregationAlgorithm} are incompatible with $weights"
        }
        for (need in algorithm.path("requires")) {
            require(need.asText() != "phasedTraining" && model.path("provides").containsCode(need.asText())) {
                "${training.aggregationAlgorithm} requires ${need.asText()} support"
            }
        }
        val mode = plan.personalizationMode ?: "GLOBAL_ONLY"
        require(mode == "GLOBAL_ONLY" || (mode == "LOCAL_ADAPTATION" && model.path("localAdaptation").asBoolean() &&
            !algorithm.path("participantCheckpoints").asBoolean())) { "Unsupported personalization mode $mode for this combination" }
        if (plan.secureAggregationRequired) {
            require(algorithm.path("code").asText() == "FED_AVG_PYTORCH_STATE_DICT" && mode == "GLOBAL_ONLY" &&
                plan.encryptionScheme == "PAILLIER" && plan.secureAggregationSessionId != null &&
                !plan.publicKeyRef.isNullOrBlank() && (plan.encryptedParameterScale ?: 0) > 0) {
                "Secure execution requires PyTorch FedAvg and a valid Paillier session"
            }
        }

        val schema = requireNotNull(plan.datasetId?.let(datasets::findById)) { "Local dataset schema unavailable" }
        require(schema.featureSchemaId == plan.featureSchemaId) { "Local feature schema differs from execution plan" }
        val features = schema.features.filterNot { it.isIdentifier }.associate { it.featureName to it.dataType }
        val labels = schema.labels.associate { it.labelName to it.cardinality }
        when (format) {
            RuntimeDatasetFormat.CSV, RuntimeDatasetFormat.TSV ->
                validateTable(path, format, layout, contract.required("rules"), spec, features, labels)
            RuntimeDatasetFormat.IMAGE_FOLDER -> {
                val expected = spec?.get("classes")?.map { it.asText() } ?: schema.labels.flatMap { it.classLabels }
                require(expected.size >= 2 && expected.toSet() == schema.labels.flatMap { it.classLabels }.toSet()) {
                    "Image classes differ from the feature schema"
                }
                for (split in listOf(path.resolve("train"), path.resolve("val"))) {
                    if (split.fileName.toString() == "val" && !Files.exists(split)) continue
                    val classes = Files.list(split).use { dirs ->
                        dirs.filter { Files.isDirectory(it) }.map { it.fileName.toString() }.toList()
                    }
                    require(classes.toSet() == expected.toSet()) { "Image classes differ in ${split.fileName}" }
                }
            }
            else -> {
                requireNotNull(spec) { "$format requires an explicit input mapping" }
                val data = StructuredDatasetInspector.inspect(path, format)
                require(features.keys.containsAll(data.features) && labels[data.label] == data.cardinality) {
                    "Structured dataset fields or label cardinality differ from the local schema"
                }
                if (format == RuntimeDatasetFormat.GRAPH_JSON) {
                    require(spec["nodesKey"].asText() == data.nodesKey && spec["adjacencyKey"].asText() in data.features &&
                        spec["adjacencyKey"] != spec["nodesKey"] && spec["labelsKey"].asText() == data.label &&
                        spec["classCount"].asInt() == data.cardinality && spec["featureIndices"].all { it.asLong() < data.width }) {
                        "Graph keys, feature indices or label dimensions do not match"
                    }
                } else {
                    require(spec["imageKey"].asText() in data.features && spec["maskKey"].asText() == data.label &&
                        spec["channels"].all { it.asLong() < data.width } && layout == "segmentation-${data.spatialDimensions}d-v1") {
                        "Tensor keys, channels or spatial dimensions do not match"
                    }
                }
            }
        }
    }

    private fun parse(raw: String?): JsonNode? = raw?.takeIf { it.isNotBlank() }?.let { mapper.readTree(it) }

    private fun validateTable(path: Path, format: RuntimeDatasetFormat, layout: String, rules: JsonNode,
                              spec: JsonNode?, features: Map<String, String>, labels: Map<String, Int>) {
        val header = format.parser().parse(Files.newBufferedReader(path)).use { parser ->
            val rows = parser.iterator()
            require(rows.hasNext()) { "Empty $format dataset" }
            val columns = rows.next().map { it.removePrefix("\uFEFF") }
            require(columns.distinct().size == columns.size && rows.hasNext() && rows.next().size() == columns.size) {
                "Invalid $format header or sample"
            }
            columns
        }
        if (spec == null) {
            require(format == RuntimeDatasetFormat.CSV || layout == "text-v1") { "Missing delimiter mapping" }
            if (layout == "tabular-v1" || layout == "mlp-v1") {
                require(properties.labelColumn in header && properties.labelColumn in labels) {
                    "Missing configured label ${properties.labelColumn}; specify modelInputConfig"
                }
            }
            return
        }
        spec.get("delimiter")?.let {
            require(it.asText() == if (format == RuntimeDatasetFormat.TSV) "\t" else ",") { "Delimiter does not match $format" }
        }
        fun names(node: JsonNode): List<String> = if (node.isArray) node.flatMap { names(it) } else listOf(node.asText())
        val selected = rules.path("distinct").flatMap { names(spec.required(it.asText())) }
        spec.get("preprocessing")?.let { preprocessing ->
            val width = rules.required("normalizationAxes").sumOf { spec.required(it.asText()).size() }
            for (key in listOf("mean", "std")) {
                val vector = preprocessing.required(key)
                require(vector.size() == width && vector.all { it.asDouble().isFinite() && (key != "std" || it.asDouble() > 0) }) {
                    "Invalid preprocessing.$key: expected $width finite values and positive standard deviations."
                }
            }
        }
        require(selected.distinct().size == selected.size) { "Duplicate input or label names" }
        rules.path("features").fields().forEach { (key, types) ->
            for (name in names(spec.required(key))) {
                require(name in header && types.containsCode(features[name])) { "Missing or incompatible $format feature: $name" }
            }
        }
        val label = spec["label"].asText()
        val cardinality = spec["classCount"]?.asInt() ?: rules.path("labels").path("label").asInt()
        require(label in header && labels[label] == cardinality) { "Missing label $label or expected $cardinality classes" }
        if (layout == "sequence-classifier-v1" || layout == "bilstm-v1") {
            val channels = spec["channels"]
            val steps = channels[0].size()
            require(channels.all { it.size() == steps }) { "Unequal sequence lengths" }
            if (spec.has("preprocessing")) return
            val sidecar = mapper.readTree(path.resolveSibling("${path.fileName}.schema.json").toFile())
            if (layout == "bilstm-v1") {
                require(sidecar.path("windowHours").asInt() == steps && steps in setOf(12, 24) &&
                    sidecar.path("target").asText() in setOf("Na", "K")) { "Invalid BiLSTM target or time window" }
            } else {
                val stats = sidecar.path("stats")
                val dimensions = listOf(channels.size(), channels.size(), spec["staticFields"].size(), spec["staticFields"].size())
                require(sidecar.path("staticFeatures") == spec["staticFields"] && stats.map { it.size() } == dimensions &&
                    stats.withIndex().all { (i, values) -> values.isArray && values.all {
                        it.isNumber && it.asDouble().isFinite() && (i % 2 == 0 || it.asDouble() > 0)
                    } }) {
                    "Static field order or sequence normalization dimensions differ"
                }
            }
        }
    }
}
