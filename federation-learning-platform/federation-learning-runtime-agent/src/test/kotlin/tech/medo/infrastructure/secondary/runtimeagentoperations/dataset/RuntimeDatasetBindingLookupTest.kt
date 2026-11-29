package tech.medo.infrastructure.secondary.runtimeagentoperations.dataset

import java.time.LocalDateTime
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate

@SpringBootTest(properties = [
    "spring.docker.compose.enabled=false",
    "spring.flyway.enabled=false",
    "spring.datasource.url=jdbc:h2:mem:dataset-binding-query;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "axon.axonserver.enabled=false",
    "axon.axonserver.event-store.enabled=false",
    "axon.update-check.disabled=true",
    "medol.axon.event-storage=inmemory",
])
class RuntimeDatasetBindingLookupTest(
    @Autowired private val lookup: RuntimeDatasetBindingLookup,
    @Autowired private val jdbc: JdbcTemplate,
) {
    @Test
    fun selectsTheLatestMatchingFormatBeforeLimitingResults() {
        val datasetId = UUID.randomUUID()
        val oldCsv = UUID.randomUUID()
        val otherDatasetCsv = UUID.randomUUID()
        val image = UUID.randomUUID()
        val time = LocalDateTime.of(2026, 1, 1, 0, 0)
        val rows = (1..25).map {
            arrayOf<Any?>(UUID.randomUUID(), datasetId, " IMAGE-FOLDER ", "image-$it", time.plusDays(it.toLong()))
        } + listOf(
            arrayOf<Any?>(image, datasetId, "IMAGEFOLDER", "newest-image", time.plusDays(100)),
            arrayOf<Any?>(oldCsv, datasetId, "csv", "old-csv", time),
            arrayOf<Any?>(otherDatasetCsv, UUID.randomUUID(), "csv", "other-dataset-csv", time.plusDays(50)),
            arrayOf<Any?>(UUID.randomUUID(), datasetId, " CSV ", "recent-csv", time.plusDays(1)),
            arrayOf<Any?>(UUID.randomUUID(), datasetId, "csv", "undated-csv", null),
        )
        jdbc.batchUpdate(
            """insert into runtime_dataset_binding_catalog
                (runtime_dataset_binding_id, dataset_id, data_format, file_path, configured_at)
                values (?, ?, ?, ?, ?)""",
            rows,
        )

        assertEquals("recent-csv", lookup.find(datasetId, RuntimeDatasetFormat.CSV, null)?.filePath)
        assertEquals("recent-csv", lookup.find(datasetId, RuntimeDatasetFormat.CSV, UUID.randomUUID())?.filePath)
        assertEquals("newest-image", lookup.find(datasetId, RuntimeDatasetFormat.IMAGE_FOLDER, null)?.filePath)
        assertEquals("old-csv", lookup.find(datasetId, RuntimeDatasetFormat.CSV, oldCsv)?.filePath)
        assertNull(lookup.find(datasetId, RuntimeDatasetFormat.CSV, image))
        assertNull(lookup.find(datasetId, RuntimeDatasetFormat.CSV, otherDatasetCsv))
    }
}
