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

data class RuntimeDatasetBindingMatch(val filePath: String?)

enum class RuntimeDatasetFormat(val aliases: Set<String>) {
    CSV(setOf("csv")),
    IMAGE_FOLDER(setOf("image_folder", "imagefolder"));

    fun matches(value: String?): Boolean = value?.trim()?.lowercase()?.replace('-', '_') in aliases
}

fun interface RuntimeDatasetBindingLookup {
    fun find(datasetId: UUID, format: RuntimeDatasetFormat, bindingId: UUID?): RuntimeDatasetBindingMatch?
}

@Repository
class JpaRuntimeDatasetBindingLookup(
    private val bindings: SpringDataRuntimeDatasetBindingCatalogReadModelRepository,
    private val catalog: RuntimeDatasetBindingCatalogReadModelRepository,
    private val accessPolicy: ReadModelAccessPolicyFilter,
) : RuntimeDatasetBindingLookup {
    override fun find(datasetId: UUID, format: RuntimeDatasetFormat, bindingId: UUID?): RuntimeDatasetBindingMatch? {
        // An explicitly selected binding wins. An incompatible selected binding must not resolve to another path.
        if (bindingId != null) {
            val selected = catalog.findByIdWithAccessPolicy(bindingId)
            if (selected != null) {
                return selected
                    .takeIf { it.datasetId == datasetId && format.matches(it.dataFormat) }
                    ?.let { RuntimeDatasetBindingMatch(it.filePath) }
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
            builder.and(builder.equal(root.get<UUID>("datasetId"), datasetId), normalized.`in`(format.aliases))
        }
        val access = accessPolicy.specification<RuntimeDatasetBindingCatalogReadModelEntity>(
            contextName = "RuntimeAgentOperations",
            readModelName = "RuntimeDatasetBindingCatalog",
            policy = ReadModelAccessPolicy(name = null, fields = emptyList()),
        )
        val match: Optional<RuntimeDatasetBindingCatalogReadModelEntity> =
            bindings.findBy(matchingBinding.and(access)) { query -> query.first() }
        return match.map { RuntimeDatasetBindingMatch(it.filePath) }.orElse(null)
    }
}
