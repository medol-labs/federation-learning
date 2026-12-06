package tech.medo.domain.datasetgovernance.supersedefeatureschemaversion

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import tech.medo.datasetgovernance.domain.states.FeatureSchemaStateEnum
import tech.medo.datasetgovernance.events.FeatureSchemaVersionSupersededEvent
import tech.medo.datasetgovernance.featureschema.FeatureSchemaState
import tech.medo.datasetgovernance.featureschemacatalog.FeatureSchemaCatalogReadModel
import tech.medo.datasetgovernance.featureschemacatalog.FeatureSchemaCatalogReadModelRepository
import tech.medo.datasetgovernance.featureschemacatalog.FeatureSchemaCatalogReadModelCriteria
import tech.medo.datasetgovernance.featureschemacatalog.FeatureSchemaCatalogReadModelProjection
import tech.medo.datasetgovernance.supersedefeatureschemaversion.SupersedeFeatureSchemaVersionCommand
import tech.medo.shared.domain.CommandRejectedException
import java.util.UUID

class SupersedeFeatureSchemaVersionDecisionComponentTest {
    private val oldId = UUID.randomUUID()
    private val newId = UUID.randomUUID()
    private val command = SupersedeFeatureSchemaVersionCommand(oldId, newId, null, "risk", "v2")
    private val state = FeatureSchemaState().apply {
        featureSchemaId = oldId
        featureDomain = "risk"
        version = "v2"
        currentState = FeatureSchemaStateEnum.Published
    }
    private var target: FeatureSchemaCatalogReadModel? = null
    private val schemas = object : FeatureSchemaCatalogReadModelRepository {
        override fun findById(id: UUID) = target?.takeIf { it.featureSchemaId == id }
        override fun findByIdWithAccessPolicy(id: UUID) = findById(id)
        override fun findAll(pageable: Pageable): Page<FeatureSchemaCatalogReadModel> = Page.empty()
        override fun findAllByCriteria(criteria: FeatureSchemaCatalogReadModelCriteria?, pageable: Pageable):
            Page<FeatureSchemaCatalogReadModel> = Page.empty()
        override fun findProjectionById(id: UUID): FeatureSchemaCatalogReadModelProjection? = null
        override fun save(projection: FeatureSchemaCatalogReadModelProjection) = error("Read-only fixture")
    }
    private val decision = SupersedeFeatureSchemaVersionDecisionComponent(schemas)

    @Test
    fun recordsActualPreviousVersionAndOrdersNumericVersionParts() {
        target = successor()
        val event = decision.decide(command, state).single() as FeatureSchemaVersionSupersededEvent
        assertEquals("v2", event.supersededVersion)
        assertEquals(newId, event.supersededByFeatureSchemaId)
    }

    @Test
    fun rejectsCrossDomainUnpublishedOrOlderSuccessors() {
        for (candidate in listOf(successor(domain = "another"), successor(status = "Draft"), successor(version = "v1"))) {
            target = candidate
            assertThrows(CommandRejectedException::class.java) { decision.decide(command, state) }
        }
    }

    private fun successor(domain: String = "risk", version: String = "v10", status: String = "Published") =
        FeatureSchemaCatalogReadModel(newId, domain, version, null, emptyList(), emptyList(), 0, status, null, false)
}
