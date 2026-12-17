package tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.validatedatasetcontract

import tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.RuntimeDatasetBindingLookup
import tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.RuntimeDatasetBindingMatch
import tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.RuntimeDatasetFormat
import tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.parser
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.resolveRuntimeDatasetPath
import tech.medo.runtimeagentoperations.datasetcapability.DatasetCapabilityReadModel
import tech.medo.runtimeagentoperations.datasetcapability.DatasetCapabilityReadModelRepository
import tech.medo.runtimeagentoperations.validatedatasetcontract.ValidateDatasetContractInput
import tech.medo.runtimeagentoperations.validatedatasetcontract.ValidateDatasetContractResult
import tech.medo.runtimeagentoperations.validatedatasetcontract.ValidateDatasetContractService
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.math.BigDecimal
import java.math.RoundingMode
import java.nio.file.Files
import java.nio.file.Path

@Component
class CsvFileValidateDatasetContractAdapter(
    private val bindingRepository: RuntimeDatasetBindingLookup,
    private val datasetCapabilityRepository: DatasetCapabilityReadModelRepository,
    @Value("\${runtime-agent.local-runtime-engine.dataset-host-root:../../volumes/datasets}")
    private val datasetHostRoot: String = "../../volumes/datasets",
    @Value("\${runtime-agent.local-runtime-engine.dataset-container-root:/workspace/datasets}")
    private val datasetContainerRoot: String = "/workspace/datasets"
) : ValidateDatasetContractService {
    override fun supports(input: ValidateDatasetContractInput): Boolean =
        findDelimitedBinding(input) != null

    override fun execute(input: ValidateDatasetContractInput): ValidateDatasetContractResult {
        val datasetCapability = datasetCapabilityRepository.findById(input.datasetId)
            ?: return rejected("Dataset feature schema snapshot was not found for dataset ${input.datasetId}.")
        if (datasetCapability.featureSchemaId != input.featureSchemaId) {
            return rejected(
                "Dataset feature schema mismatch. Expected ${input.featureSchemaId}, found ${datasetCapability.featureSchemaId}."
            )
        }
        if (datasetCapability.features.isEmpty()) {
            return rejected("Dataset feature schema snapshot has no features for dataset ${input.datasetId}.")
        }

        val binding = findDelimitedBinding(input)
            ?: return rejected("Delimited runtime dataset binding was not found for dataset ${input.datasetId}.")

        val format = binding.format
        val filePath = binding.filePath?.trim()
        if (filePath.isNullOrEmpty()) {
            return rejected("$format runtime dataset binding filePath is required.")
        }

        val path = resolveRuntimeDatasetPath(filePath, datasetHostRoot, datasetContainerRoot)
        if (!Files.isRegularFile(path)) {
            return rejected("$format dataset file does not exist: $filePath")
        }
        if (!Files.isReadable(path)) {
            return rejected("$format dataset file is not readable: $filePath")
        }

        val profile = try {
            readCsvProfile(path, format, datasetCapability)
        } catch (_: IOException) {
            return rejected("$format dataset could not be read as a valid $format file.")
        } catch (_: IllegalStateException) {
            return rejected("$format dataset could not be read as a valid $format file.")
        } ?: return rejected("$format dataset file is empty: $filePath")

        if (profile.headerColumns.isEmpty()) {
            return rejected("$format dataset file has no readable header: $filePath")
        }
        if (profile.sampleRowCount == 0) {
            return rejected("$format dataset file has no readable sample row: $filePath")
        }

        val schemaResult = profile.validateSchema()
        val qualityScore = profile.qualityScore()
        val nonIidScore = profile.nonIidScore()
        return if (schemaResult.schemaCompatible && schemaResult.labelCompatible) {
            ValidateDatasetContractResult.Succeeded(
                schemaCompatible = schemaResult.schemaCompatible,
                labelCompatible = schemaResult.labelCompatible,
                qualityScore = qualityScore,
                nonIidScore = nonIidScore
            )
        } else {
            ValidateDatasetContractResult.Rejected(
                schemaCompatible = schemaResult.schemaCompatible,
                labelCompatible = schemaResult.labelCompatible,
                qualityScore = qualityScore,
                nonIidScore = nonIidScore,
                failureReason = schemaResult.failureReason
            )
        }
    }

    private fun rejected(reason: String): ValidateDatasetContractResult.Rejected =
        ValidateDatasetContractResult.Rejected(
            schemaCompatible = false,
            labelCompatible = false,
            qualityScore = BigDecimal.ZERO.setScale(SCORE_SCALE, RoundingMode.HALF_UP),
            nonIidScore = BigDecimal.ZERO.setScale(SCORE_SCALE, RoundingMode.HALF_UP),
            failureReason = reason
        )

    private fun findDelimitedBinding(input: ValidateDatasetContractInput): RuntimeDatasetBindingMatch? =
        bindingRepository.resolve(input.datasetId, RuntimeDatasetFormat.delimited, null)

    private fun readCsvProfile(path: Path, format: RuntimeDatasetFormat, dataset: DatasetCapabilityReadModel): CsvProfile? {
        Files.newBufferedReader(path).use { reader ->
            format.parser().parse(reader).use { parser ->
                val rows = parser.iterator()
                if (!rows.hasNext()) return null
                val header = rows.next().map { it.removePrefix("\uFEFF").trim() }
                val positions = header.mapIndexed { index, column -> normalize(column) to index }.toMap()
                val featureErrors = linkedSetOf<String>()
                val labelErrors = linkedSetOf<String>()
                if (header.any { it.isBlank() } || positions.size != header.size) {
                    featureErrors.add("$format requires nonempty, distinct column names.")
                }
                val features = dataset.features.mapNotNull { field ->
                    val index = positions[normalize(field.featureName)]
                    if (index == null && field.required) featureErrors.add("$format dataset is missing feature columns: ${field.featureName}.")
                    index?.let { it to field }
                }
                val labels = dataset.labels.mapNotNull { field ->
                    val index = positions[normalize(field.labelName)]
                    if (index == null) labelErrors.add("$format dataset is missing label columns: ${field.labelName}.")
                    index?.let { it to field }
                }
                var rowCount = 0
                var invalidRows = 0
                var missingCells = 0
                while (rows.hasNext()) {
                    val cells = rows.next()
                    rowCount++
                    if (cells.size() != header.size) invalidRows++
                    missingCells += header.indices.count { it >= cells.size() || cells[it].isBlank() }
                    for ((index, feature) in features) {
                        val value = if (index < cells.size()) cells[index].trim() else ""
                        if ((value.isEmpty() && !feature.nullable) || (value.isNotEmpty() && !matchesType(value, feature.dataType))) {
                            featureErrors.add("$format feature ${feature.featureName} has an invalid or missing value.")
                        }
                    }
                    for ((index, label) in labels) {
                        val value = if (index < cells.size()) cells[index].trim() else ""
                        if (value.isEmpty() || !matchesType(value, label.dataType)
                            || (!label.isMultilabel && label.classLabels.isNotEmpty() && value !in label.classLabels)) {
                            labelErrors.add("$format label ${label.labelName} has an invalid or missing value.")
                        }
                    }
                }
                if (invalidRows > 0) featureErrors.add("$format records do not match the header width.")
                return CsvProfile(header, rowCount, invalidRows, missingCells, rowCount * header.size, featureErrors, labelErrors)
            }
        }
    }

    private fun matchesType(value: String, type: String): Boolean = when (type.uppercase()) {
        "INTEGER", "INT", "LONG" -> value.toBigIntegerOrNull() != null
        "DECIMAL", "DOUBLE", "FLOAT", "NUMBER" -> value.toBigDecimalOrNull() != null
        "BOOLEAN" -> value.lowercase() in setOf("true", "false", "1", "0")
        "DATETIME", "DATE" -> runCatching { LocalDate.parse(value) }.isSuccess ||
            runCatching { LocalDateTime.parse(value) }.isSuccess ||
            runCatching { OffsetDateTime.parse(value) }.isSuccess
        else -> true
    }

    private data class CsvProfile(
        val headerColumns: List<String>,
        val sampleRowCount: Int,
        val invalidRowCount: Int,
        val missingCellCount: Int,
        val totalCellCount: Int,
        val featureErrors: Set<String>,
        val labelErrors: Set<String>
    ) {
        fun qualityScore(): BigDecimal {
            if (sampleRowCount == 0 || totalCellCount == 0) {
                return BigDecimal.ZERO
            }
            val invalidPenalty = invalidRowCount.toBigDecimal()
                .divide(sampleRowCount.toBigDecimal(), SCORE_SCALE, RoundingMode.HALF_UP)
            val missingPenalty = missingCellCount.toBigDecimal()
                .divide(totalCellCount.toBigDecimal(), SCORE_SCALE, RoundingMode.HALF_UP)
            return (BigDecimal.ONE - invalidPenalty - missingPenalty)
                .coerceIn(BigDecimal.ZERO, BigDecimal.ONE)
                .setScale(SCORE_SCALE, RoundingMode.HALF_UP)
        }

        fun nonIidScore(): BigDecimal =
            BigDecimal.ZERO.setScale(SCORE_SCALE, RoundingMode.HALF_UP)

        fun validateSchema(): SchemaValidationResult =
            SchemaValidationResult(featureErrors.isEmpty(), labelErrors.isEmpty(), (featureErrors + labelErrors).joinToString(" "))
    }

    private data class SchemaValidationResult(
        val schemaCompatible: Boolean,
        val labelCompatible: Boolean,
        val failureReason: String
    )

    private fun BigDecimal.coerceIn(minimum: BigDecimal, maximum: BigDecimal): BigDecimal =
        when {
            this < minimum -> minimum
            this > maximum -> maximum
            else -> this
        }

    private companion object {
        private const val SCORE_SCALE = 4

        private fun normalize(value: String?): String =
            value?.trim()?.lowercase()?.replace("-", "_") ?: ""
    }
}
