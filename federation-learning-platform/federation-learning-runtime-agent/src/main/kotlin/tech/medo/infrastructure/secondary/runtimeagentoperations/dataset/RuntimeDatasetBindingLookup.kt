package tech.medo.infrastructure.secondary.runtimeagentoperations.dataset

import java.util.Optional
import java.util.UUID
import org.springframework.data.jpa.domain.Specification
import org.springframework.stereotype.Repository
import tech.medo.runtimeagentoperations.infrastructure.secondary.persistence.runtimedatasetbindingcatalogreadmodel.RuntimeDatasetBindingCatalogReadModelEntity
import tech.medo.runtimeagentoperations.infrastructure.secondary.persistence.runtimedatasetbindingcatalogreadmodel.SpringDataRuntimeDatasetBindingCatalogReadModelRepository
import tech.medo.runtimeagentoperations.runtimedatasetbindingcatalog.RuntimeDatasetBindingCatalogReadModelRepository
import tech.medo.shared.application.access.ReadModelAccessPolicy
import tech.medo.shared.application.access.ReadModelAccessPolicyFilter

data class RuntimeDatasetBindingMatch(val filePath: String?, val format: RuntimeDatasetFormat = RuntimeDatasetFormat.CSV)

enum class RuntimeDatasetFormat(val aliases: Set<String>) {
    CSV(setOf("csv")),
    TSV(setOf("tsv")),
    GRAPH_JSON(setOf("graph_json")),
    TENSOR_DATASET(setOf("tensor_dataset")),
    IMAGE_FOLDER(setOf("image_folder", "imagefolder"));

    fun matches(value: String?): Boolean = value?.trim()?.lowercase()?.replace('-', '_') in aliases

    companion object {
        val delimited = setOf(CSV, TSV)
        val structured = setOf(GRAPH_JSON, TENSOR_DATASET)
    }
}

fun RuntimeDatasetFormat.parser(): org.apache.commons.csv.CSVFormat =
    org.apache.commons.csv.CSVFormat.DEFAULT.withDelimiter(if (this == RuntimeDatasetFormat.TSV) '\t' else ',')

fun interface RuntimeDatasetBindingLookup {
    fun find(datasetId: UUID, format: RuntimeDatasetFormat, bindingId: UUID?): RuntimeDatasetBindingMatch?

    fun resolve(datasetId: UUID, formats: Set<RuntimeDatasetFormat>, bindingId: UUID?): RuntimeDatasetBindingMatch? =
        formats.firstNotNullOfOrNull { format -> find(datasetId, format, bindingId)?.copy(format = format) }
}

@Repository
class JpaRuntimeDatasetBindingLookup(
    private val bindings: SpringDataRuntimeDatasetBindingCatalogReadModelRepository,
    private val catalog: RuntimeDatasetBindingCatalogReadModelRepository,
    private val accessPolicy: ReadModelAccessPolicyFilter,
) : RuntimeDatasetBindingLookup {
    override fun find(datasetId: UUID, format: RuntimeDatasetFormat, bindingId: UUID?): RuntimeDatasetBindingMatch? {
        return lookup(datasetId, setOf(format), bindingId)
    }

    override fun resolve(datasetId: UUID, formats: Set<RuntimeDatasetFormat>, bindingId: UUID?): RuntimeDatasetBindingMatch? {
        // Contract commands only carry datasetId. Pick the latest binding before routing by format.
        val candidates = if (bindingId == null) RuntimeDatasetFormat.entries.toSet() else formats
        return lookup(datasetId, candidates, bindingId)?.takeIf { it.format in formats }
    }

    private fun lookup(datasetId: UUID, formats: Set<RuntimeDatasetFormat>, bindingId: UUID?): RuntimeDatasetBindingMatch? {
        // An explicitly selected binding wins. An incompatible selected binding must not resolve to another path.
        if (bindingId != null) {
            val selected = catalog.findByIdWithAccessPolicy(bindingId)
            if (selected != null) {
                val format = formats.firstOrNull { it.matches(selected.dataFormat) } ?: return null
                return if (selected.datasetId == datasetId) RuntimeDatasetBindingMatch(selected.filePath, format) else null
            }
        }

        val matchingBinding = Specification<RuntimeDatasetBindingCatalogReadModelEntity> { root, query, builder ->
            val normalized = builder.function(
                "replace", String::class.java,
                builder.lower(builder.trim(root.get("dataFormat"))), builder.literal("-"), builder.literal("_"),
            )
            val configuredAt = root.get<java.time.LocalDateTime>("configuredAt")
            query?.orderBy(
                builder.asc(builder.selectCase<Int>().`when`(builder.isNull(configuredAt), 1).otherwise(0)),
                builder.desc(configuredAt),
                builder.asc(root.get<UUID>("runtimeDatasetBindingId")),
            )
            builder.and(builder.equal(root.get<UUID>("datasetId"), datasetId), normalized.`in`(formats.flatMap { it.aliases }))
        }
        val access = accessPolicy.specification<RuntimeDatasetBindingCatalogReadModelEntity>(
            contextName = "RuntimeAgentOperations",
            readModelName = "RuntimeDatasetBindingCatalog",
            policy = ReadModelAccessPolicy(name = null, fields = emptyList()),
        )
        val match: Optional<RuntimeDatasetBindingCatalogReadModelEntity> =
            bindings.findBy(matchingBinding.and(access)) { query -> query.first() }
        return match.map { row -> RuntimeDatasetBindingMatch(row.filePath, formats.first { it.matches(row.dataFormat) }) }.orElse(null)
    }
}
