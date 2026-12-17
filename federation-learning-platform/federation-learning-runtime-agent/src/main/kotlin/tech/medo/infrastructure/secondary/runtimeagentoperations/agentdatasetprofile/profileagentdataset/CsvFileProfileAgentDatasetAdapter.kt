package tech.medo.infrastructure.secondary.runtimeagentoperations.agentdatasetprofile.profileagentdataset

import tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.RuntimeDatasetBindingLookup
import tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.RuntimeDatasetBindingMatch
import tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.RuntimeDatasetFormat
import tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.parser
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.CsvDatasetProperties
import tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.resolveRuntimeDatasetPath
import tech.medo.runtimeagentoperations.profileagentdataset.ProfileAgentDatasetInput
import tech.medo.runtimeagentoperations.profileagentdataset.ProfileAgentDatasetResult
import tech.medo.runtimeagentoperations.profileagentdataset.ProfileAgentDatasetService
import java.math.BigDecimal
import java.math.RoundingMode
import java.nio.file.Files
import java.nio.file.Path

@Component
class CsvFileProfileAgentDatasetAdapter(
    private val bindingRepository: RuntimeDatasetBindingLookup,
    private val properties: CsvDatasetProperties,
    @Value("\${runtime-agent.local-runtime-engine.dataset-host-root:../../volumes/datasets}")
    private val datasetHostRoot: String = "../../volumes/datasets",
    @Value("\${runtime-agent.local-runtime-engine.dataset-container-root:/workspace/datasets}")
    private val datasetContainerRoot: String = "/workspace/datasets",
    private val datasets: tech.medo.runtimeagentoperations.datasetcapability.DatasetCapabilityReadModelRepository? = null,
) : ProfileAgentDatasetService {
    override fun supports(input: ProfileAgentDatasetInput): Boolean =
        findDelimitedBinding(input) != null

    override fun execute(input: ProfileAgentDatasetInput): ProfileAgentDatasetResult {
        val binding = findDelimitedBinding(input)
            ?: return rejected("Delimited runtime dataset binding was not found for binding ${input.runtimeDatasetBindingId}.")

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

        val expectedLabelColumns = datasets?.findById(input.datasetId)
            ?.takeIf { it.featureSchemaId == input.featureSchemaId && it.labels.isNotEmpty() }
            ?.labels?.map { it.labelName.normalized() }?.toSet() ?: properties.normalizedLabelColumns()
        val profile = try {
            readCsvProfile(path, format, expectedLabelColumns)
        } catch (e: Exception) {
            return rejected("$format dataset could not be parsed: ${e.message}")
        }
            ?: return rejected("$format dataset file is empty: $filePath")

        if (profile.headerColumns.isEmpty()) {
            return rejected("$format dataset file has no readable header: $filePath")
        }

        return ProfileAgentDatasetResult.Succeeded(
            sampleCount = profile.sampleRowCount,
            featureCount = profile.headerColumns.size,
            schemaCompatible = profile.invalidRowCount == 0,
            labelCompatible = profile.labelIndex != null,
            missingValueRate = profile.missingValueRate(),
            duplicateRate = profile.duplicateRate(),
            qualityScore = profile.qualityScore(),
            nonIidScore = BigDecimal.ZERO.setScale(SCORE_SCALE, RoundingMode.HALF_UP),
            classBalanceScore = profile.classBalanceScore()
        )
    }

    private fun rejected(reason: String): ProfileAgentDatasetResult.Rejected =
        ProfileAgentDatasetResult.Rejected(failureReason = reason)

    private fun findDelimitedBinding(input: ProfileAgentDatasetInput): RuntimeDatasetBindingMatch? =
        bindingRepository.resolve(input.datasetId, RuntimeDatasetFormat.delimited, input.runtimeDatasetBindingId)

    private fun readCsvProfile(path: Path, format: RuntimeDatasetFormat, expectedLabelColumns: Set<String>): CsvProfile? {
        format.parser().parse(Files.newBufferedReader(path)).use { parser ->
            val iterator = parser.iterator()
            if (!iterator.hasNext()) return null
            val headerColumns = iterator.next().map { it.removePrefix("\uFEFF").trim() }
            val labelIndex = headerColumns.indexOfFirst { it.normalized() in expectedLabelColumns }.takeIf { it >= 0 }
            val rows = mutableSetOf<List<String>>()
            val labelCounts = mutableMapOf<String, Int>()
            var sampleRowCount = 0
            var invalidRowCount = 0
            var duplicateRowCount = 0
            var missingCellCount = 0
            var totalCellCount = 0

            while (iterator.hasNext()) {
                val cells = iterator.next().map { it.trim() }
                if (cells.size == 1 && cells.first().isBlank()) continue
                sampleRowCount += 1
                if (!rows.add(cells)) {
                    duplicateRowCount += 1
                }
                if (cells.size != headerColumns.size) {
                    invalidRowCount += 1
                }
                totalCellCount += headerColumns.size
                missingCellCount += cells.take(headerColumns.size).count { it.isBlank() }
                if (cells.size < headerColumns.size) {
                    missingCellCount += headerColumns.size - cells.size
                }
                if (labelIndex != null && labelIndex < cells.size) {
                    val label = cells[labelIndex].trim()
                    if (label.isNotEmpty()) {
                        labelCounts[label] = (labelCounts[label] ?: 0) + 1
                    }
                }
            }

            return CsvProfile(
                headerColumns = headerColumns,
                sampleRowCount = sampleRowCount,
                invalidRowCount = invalidRowCount,
                duplicateRowCount = duplicateRowCount,
                missingCellCount = missingCellCount,
                totalCellCount = totalCellCount,
                labelIndex = labelIndex,
                labelCounts = labelCounts
            )
        }
    }

    private fun String?.normalized(): String =
        this?.trim()?.lowercase()?.replace("-", "_") ?: ""

    private fun CsvDatasetProperties.normalizedLabelColumns(): Set<String> =
        labelColumns.map { it.normalized() }.filter { it.isNotBlank() }.toSet()

    private data class CsvProfile(
        val headerColumns: List<String>,
        val sampleRowCount: Int,
        val invalidRowCount: Int,
        val duplicateRowCount: Int,
        val missingCellCount: Int,
        val totalCellCount: Int,
        val labelIndex: Int?,
        val labelCounts: Map<String, Int>
    ) {
        fun missingValueRate(): BigDecimal =
            ratio(missingCellCount, totalCellCount)

        fun duplicateRate(): BigDecimal =
            ratio(duplicateRowCount, sampleRowCount)

        fun qualityScore(): BigDecimal {
            if (sampleRowCount == 0 || totalCellCount == 0) {
                return BigDecimal.ZERO.setScale(SCORE_SCALE, RoundingMode.HALF_UP)
            }
            val invalidPenalty = ratio(invalidRowCount, sampleRowCount)
            return (BigDecimal.ONE - invalidPenalty - missingValueRate() - duplicateRate())
                .coerceIn(BigDecimal.ZERO, BigDecimal.ONE)
                .setScale(SCORE_SCALE, RoundingMode.HALF_UP)
        }

        fun classBalanceScore(): BigDecimal? {
            val labeledRows = labelCounts.values.sum()
            if (labelIndex == null || labeledRows == 0 || labelCounts.size <= 1) {
                return null
            }
            val maxShare = labelCounts.values.max().toBigDecimal()
                .divide(labeledRows.toBigDecimal(), SCORE_SCALE, RoundingMode.HALF_UP)
            return (BigDecimal.ONE - maxShare)
                .multiply(BigDecimal("2"))
                .coerceIn(BigDecimal.ZERO, BigDecimal.ONE)
                .setScale(SCORE_SCALE, RoundingMode.HALF_UP)
        }

        private fun ratio(numerator: Int, denominator: Int): BigDecimal =
            if (denominator == 0) {
                BigDecimal.ZERO.setScale(SCORE_SCALE, RoundingMode.HALF_UP)
            } else {
                numerator.toBigDecimal().divide(denominator.toBigDecimal(), SCORE_SCALE, RoundingMode.HALF_UP)
            }
    }

    private fun BigDecimal.coerceIn(minimum: BigDecimal, maximum: BigDecimal): BigDecimal =
        when {
            this < minimum -> minimum
            this > maximum -> maximum
            else -> this
        }

    private companion object {
        private const val SCORE_SCALE = 4
    }
}
