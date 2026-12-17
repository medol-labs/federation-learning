package tech.medo.infrastructure.secondary.runtimeagentoperations.agentdatasetaccessvalidation.validateagentdatasetaccess

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.resolveRuntimeDatasetPath
import tech.medo.runtimeagentoperations.validateagentdatasetaccess.ValidateAgentDatasetAccessInput
import tech.medo.runtimeagentoperations.validateagentdatasetaccess.ValidateAgentDatasetAccessResult
import tech.medo.runtimeagentoperations.validateagentdatasetaccess.ValidateAgentDatasetAccessService
import java.nio.file.Files
import tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.RuntimeDatasetFormat
import tech.medo.infrastructure.secondary.runtimeagentoperations.dataset.parser

@Component
class CsvFileValidateAgentDatasetAccessAdapter(
    @Value("\${runtime-agent.local-runtime-engine.dataset-host-root:../../volumes/datasets}")
    private val datasetHostRoot: String = "../../volumes/datasets",
    @Value("\${runtime-agent.local-runtime-engine.dataset-container-root:/workspace/datasets}")
    private val datasetContainerRoot: String = "/workspace/datasets"
) : ValidateAgentDatasetAccessService {
    override fun supports(input: ValidateAgentDatasetAccessInput): Boolean =
        RuntimeDatasetFormat.delimited.any { it.matches(input.dataFormat) }

    override fun execute(input: ValidateAgentDatasetAccessInput): ValidateAgentDatasetAccessResult {
        fun rejected(reason: String): ValidateAgentDatasetAccessResult.Rejected =
            ValidateAgentDatasetAccessResult.Rejected(
                failureReason = reason
            )

        val format = RuntimeDatasetFormat.delimited.firstOrNull { it.matches(input.dataFormat) }
            ?: return rejected("Only CSV and TSV file dataset access validation is supported.")

        val filePath = input.filePath.trim()
        if (filePath.isEmpty()) {
            return rejected("$format dataset binding filePath is required.")
        }

        val path = resolveRuntimeDatasetPath(filePath, datasetHostRoot, datasetContainerRoot)
        if (!Files.isRegularFile(path)) {
            return rejected("$format dataset file does not exist: $filePath")
        }
        if (!Files.isReadable(path)) {
            return rejected("$format dataset file is not readable: $filePath")
        }

        return try {
            format.parser().parse(Files.newBufferedReader(path)).use { parser ->
                val rows = parser.iterator()
                if (!rows.hasNext()) return rejected("$format dataset file is empty: $path")
                val header = rows.next()
                if (header.any { it.isBlank() } || (format == RuntimeDatasetFormat.TSV && header.size() < 2)) {
                    return rejected("$format dataset file has no readable header: $path")
                }
                if (!rows.hasNext() || rows.next().size() != header.size()) {
                    return rejected("$format dataset file has no readable sample row: $path")
                }
                ValidateAgentDatasetAccessResult.Succeeded(true, true, true)
            }
        } catch (e: Exception) {
            rejected("$format dataset could not be parsed: ${e.message}")
        }
    }
}
