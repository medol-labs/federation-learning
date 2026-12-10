package tech.medo.dictionarymaintenance.dictionaryvaluecatalog

import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.data.web.PageableDefault
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.stereotype.Component
import org.springframework.web.bind.annotation.CrossOrigin
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import tech.jhipster.service.filter.RangeFilter
import tech.medo.shared.application.export.DataExportColumn
import tech.medo.shared.application.export.DataExportExecutionResult
import tech.medo.shared.application.export.DataExportExecutionTask
import tech.medo.shared.application.export.DataExportRequest
import tech.medo.shared.application.export.DataExportResourceExecutor
import tech.medo.shared.application.export.DataExportService
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.UUID
import tech.medo.dictionarymaintenance.domain.states.DictionaryValueStateEnum

@CrossOrigin
@RestController
@RequestMapping("/dictionaryvalue/dictionaryvaluecatalog")
class DictionaryValueCatalogReadModelResource(
    private val repository: DictionaryValueCatalogReadModelRepository,
    private val dataExportService: DataExportService
) {
    private val exportColumns = listOf(
        DataExportColumn("dictionaryValueId", "dictionaryValueId"),
        DataExportColumn("dictionaryId", "dictionaryId"),
        DataExportColumn("dictionaryCode", "dictionaryCode"),
        DataExportColumn("valueCode", "valueCode"),
        DataExportColumn("defaultDisplayName", "defaultDisplayName"),
        DataExportColumn("displayOrder", "displayOrder"),
        DataExportColumn("description", "description"),
        DataExportColumn("active", "active"),
        DataExportColumn("state", "state"),
        DataExportColumn("addedAt", "addedAt"),
        DataExportColumn("updatedAt", "updatedAt"),
        DataExportColumn("disabledAt", "disabledAt"),
        DataExportColumn("disabledReason", "disabledReason"),
        DataExportColumn("enabledAt", "enabledAt")
    )

    @PreAuthorize("hasAuthority('*:*') or hasAuthority('dictionary_value_catalog:list') or hasAuthority('dictionary_value_catalog:read')")
    @GetMapping
    fun findAll(
        criteria: DictionaryValueCatalogReadModelCriteria,
        @PageableDefault(size = 20) pageable: Pageable
    ): Page<DictionaryValueCatalogReadModel> =
        findPage(criteria, pageable)

    @PreAuthorize("hasAuthority('*:*') or hasAuthority('dictionary_value_catalog:export') or hasAuthority('dictionary_value_catalog:list') or hasAuthority('dictionary_value_catalog:read')")
    @PostMapping("/export")
    fun export(
        @RequestBody(required = false) request: DataExportRequest?,
        criteria: DictionaryValueCatalogReadModelCriteria,
        @PageableDefault(size = 20) pageable: Pageable
    ): ResponseEntity<Any> {
        val columns = dataExportService.validatedColumns(request?.columns, exportColumns)
        val snapshotUpperBound = LocalDateTime.now(ZoneOffset.UTC)
        val snapshotCriteria = applyExportSnapshot(criteria, snapshotUpperBound)
        val exportPageable = PageRequest.of(0, dataExportService.pageSize(), pageable.sort)
        val firstPage = findPage(snapshotCriteria, exportPageable)
        return dataExportService.export("dictionaryvaluecatalog", columns, snapshotCriteria, pageable.sort, firstPage, fetchPage = { nextPage ->
            findPage(snapshotCriteria, nextPage)
        }, requestedLocale = request?.requestedLocale, snapshotUpperBound = snapshotUpperBound.toInstant(ZoneOffset.UTC), protectedAccess = false)
    }


    private fun findPage(criteria: DictionaryValueCatalogReadModelCriteria, pageable: Pageable): Page<DictionaryValueCatalogReadModel> =
        repository.findAllByCriteria(criteria, pageable)

    private fun applyExportSnapshot(criteria: DictionaryValueCatalogReadModelCriteria, snapshotUpperBound: LocalDateTime): DictionaryValueCatalogReadModelCriteria {
        val projectionUpdatedAt = criteria.projectionUpdatedAt ?: RangeFilter<LocalDateTime>().also {
            criteria.projectionUpdatedAt = it
        }
        val requestedUpperBound = projectionUpdatedAt.getLessThanOrEqual()
        if (requestedUpperBound == null || requestedUpperBound.isAfter(snapshotUpperBound)) {
            projectionUpdatedAt.setLessThanOrEqual(snapshotUpperBound)
        }
        return criteria
    }



    @PreAuthorize("hasAuthority('*:*') or hasAuthority('dictionary_value_catalog:read')")
    @GetMapping("/{id}")
    fun findOne(@PathVariable id: UUID): ResponseEntity<DictionaryValueCatalogReadModel> =
        repository.findByIdWithAccessPolicy(id)?.let { ResponseEntity.ok(it) } ?: ResponseEntity.notFound().build()

}

@Component
class DictionaryValueCatalogReadModelDataExportExecutor(
    private val repository: DictionaryValueCatalogReadModelRepository,
    private val dataExportService: DataExportService,
    private val objectMapper: ObjectMapper
) : DataExportResourceExecutor {
    override val resourceName: String = "dictionaryvaluecatalog"
    private val exportColumns = listOf(
        DataExportColumn("dictionaryValueId", "dictionaryValueId"),
        DataExportColumn("dictionaryId", "dictionaryId"),
        DataExportColumn("dictionaryCode", "dictionaryCode"),
        DataExportColumn("valueCode", "valueCode"),
        DataExportColumn("defaultDisplayName", "defaultDisplayName"),
        DataExportColumn("displayOrder", "displayOrder"),
        DataExportColumn("description", "description"),
        DataExportColumn("active", "active"),
        DataExportColumn("state", "state"),
        DataExportColumn("addedAt", "addedAt"),
        DataExportColumn("updatedAt", "updatedAt"),
        DataExportColumn("disabledAt", "disabledAt"),
        DataExportColumn("disabledReason", "disabledReason"),
        DataExportColumn("enabledAt", "enabledAt")
    )

    override fun execute(task: DataExportExecutionTask): DataExportExecutionResult {
        val criteria = objectMapper.readValue<DictionaryValueCatalogReadModelCriteria>(task.criteriaJson)
        val snapshotUpperBound = LocalDateTime.ofInstant(task.snapshotUpperBound, ZoneOffset.UTC)
        applyExportSnapshot(criteria, snapshotUpperBound)
        val columns = dataExportService.columnsFromJson(task.columnsJson, exportColumns)
        val sort = dataExportService.sortFromJson(task.sortJson)
        val firstPage = repository.findAllByCriteria(criteria, PageRequest.of(0, dataExportService.pageSize(), sort))
        return dataExportService.writeCsvFile(task.fileName, columns, firstPage, requestedLocale = task.requestedLocale, requestedBy = requireNotNull(task.requestedBy) { "Export owner is required." }) { nextPage ->
            repository.findAllByCriteria(criteria, nextPage)
        }
    }

    private fun applyExportSnapshot(criteria: DictionaryValueCatalogReadModelCriteria, snapshotUpperBound: LocalDateTime): DictionaryValueCatalogReadModelCriteria {
        val projectionUpdatedAt = criteria.projectionUpdatedAt ?: RangeFilter<LocalDateTime>().also {
            criteria.projectionUpdatedAt = it
        }
        val requestedUpperBound = projectionUpdatedAt.getLessThanOrEqual()
        if (requestedUpperBound == null || requestedUpperBound.isAfter(snapshotUpperBound)) {
            projectionUpdatedAt.setLessThanOrEqual(snapshotUpperBound)
        }
        return criteria
    }
}
