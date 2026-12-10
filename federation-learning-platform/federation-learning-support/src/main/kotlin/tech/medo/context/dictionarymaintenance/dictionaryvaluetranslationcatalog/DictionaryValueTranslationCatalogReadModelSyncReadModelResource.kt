package tech.medo.dictionarymaintenance.dictionaryvaluetranslationcatalog

import org.springframework.data.domain.PageRequest
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.CrossOrigin
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import tech.medo.shared.application.outbox.MedolOutboxRepository
import tech.medo.shared.application.access.ReadModelAccessPolicyFilter
import tech.medo.shared.application.access.ReadModelAccessPolicy
import tech.medo.shared.application.access.ReadModelAccessRule

@CrossOrigin
@RestController
@RequestMapping("/sync/read-models/dictionary-maintenance/dictionary-value-translation-catalog")
class DictionaryValueTranslationCatalogReadModelSyncReadModelResource(
    private val repository: DictionaryValueTranslationCatalogReadModelRepository,
    private val outboxRepository: MedolOutboxRepository,
    private val objectMapper: ObjectMapper,
    private val accessPolicyFilter: ReadModelAccessPolicyFilter
) {
    private val mapType = object : TypeReference<Map<String, Any?>>() {}

    @PreAuthorize("hasAuthority('*:*') or hasAuthority('dictionary_value_translation_catalog:list') or hasAuthority('dictionary_value_translation_catalog:read')")
    @GetMapping
    fun findAllForSync(
        @RequestParam(defaultValue = "200") size: Int,
        @RequestParam(required = false) cursor: String?,
        @RequestParam parameters: Map<String, String>
    ): Map<String, Any?> {
        val reserved = setOf("afterSequence", "size", "cursor")
        val filters = parameters.filterKeys { it !in reserved }
        val pageNumber = cursor?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val page = repository.findAllByCriteria(null, PageRequest.of(pageNumber, size.coerceIn(1, 1000)))
        val highWatermark = outboxRepository
            .findFirstBySourceContextAndSourceNameOrderBySequenceDesc("DictionaryMaintenance", "DictionaryValueTranslationCatalog")
            ?.sequence ?: 0
        val items = page.content.mapNotNull { item ->
            val payload = objectMapper.convertValue(item, mapType)
            if (filters.any { (name, value) -> payload[name]?.toString() != value }) {
                null
            } else {
                payload
            }
        }
        return mapOf(
            "items" to items,
            "nextCursor" to if (page.hasNext()) (pageNumber + 1).toString() else null,
            "highWatermarkSequence" to highWatermark
        )
    }

    @PreAuthorize("hasAuthority('*:*') or hasAuthority('dictionary_value_translation_catalog:list') or hasAuthority('dictionary_value_translation_catalog:read')")
    @GetMapping("/deltas")
    fun findDeltasForSync(
        @RequestParam(defaultValue = "0") afterSequence: Long,
        @RequestParam(defaultValue = "200") size: Int,
        @RequestParam parameters: Map<String, String>
    ): Map<String, Any?> {
        val reserved = setOf("afterSequence", "size", "cursor")
        val filters = parameters.filterKeys { it !in reserved }
        accessPolicyFilter.requireUnrestricted("DictionaryMaintenance", "DictionaryValueTranslationCatalog", ReadModelAccessPolicy(name = "DictionaryMaintenancePublicAccess", fields = emptyList(), rules = listOf()))

        val rows = outboxRepository
            .findBySourceContextAndSourceNameAndSequenceGreaterThanOrderBySequenceAsc(
                "DictionaryMaintenance",
                "DictionaryValueTranslationCatalog",
                afterSequence,
                PageRequest.of(0, size.coerceIn(1, 1000))
            )
        val items = rows.mapNotNull { row ->
            val payload = objectMapper.readValue(row.payloadJson, mapType)
            if (filters.any { (name, value) -> payload[name]?.toString() != value }) {
                null
            } else {
                mapOf(
                    "sequence" to row.sequence,
                    "operation" to row.operation,
                    "channel" to row.channel,
                    "sourceContext" to row.sourceContext,
                    "sourceReadModel" to row.sourceName,
                    "readModelKey" to row.messageKey,
                    "eventId" to row.eventId,
                    "eventType" to row.eventType,
                    "occurredAt" to row.occurredAt,
                    "payload" to payload
                )
            }
        }
        return mapOf(
            "items" to items,
            "nextSequence" to (rows.lastOrNull()?.sequence ?: afterSequence)
        )
    }
}
