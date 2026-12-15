package tech.medo.infrastructure.secondary.runtimeagentoperations.dataset

import org.axonframework.messaging.eventhandling.EventMessage
import org.springframework.context.annotation.Primary
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.runtimeagentoperations.agentdatasetaccessvalidationcatalog.*
import tech.medo.runtimeagentoperations.events.DatasetDeclaredEvent
import tech.medo.runtimeagentoperations.runtimedatasetbindingcatalog.*

private fun JdbcTemplate.fillDataset(table: String, event: DatasetDeclaredEvent) {
    update(
        """update $table set
            dataset_name = case when trim(coalesce(dataset_name,'')) = '' then ? else dataset_name end,
            organization_name = case when trim(coalesce(organization_name,'')) = '' then ? else organization_name end,
            feature_domain = case when trim(coalesce(feature_domain,'')) = '' then ? else feature_domain end,
            feature_schema_version = case when trim(coalesce(feature_schema_version,'')) = '' then ? else feature_schema_version end
           where dataset_id = ? and organization_id = ? and feature_schema_id = ?""",
        event.datasetName, event.organizationName, event.featureDomain, event.featureSchemaVersion,
        event.datasetId, event.organizationId, event.featureSchemaId,
    )
}

@Component
@Primary
@Transactional
class BindingReferences(
    rows: RuntimeDatasetBindingCatalogReadModelRepository,
    private val jdbc: JdbcTemplate,
) : DefaultRuntimeDatasetBindingCatalogReadModelProjectionUpdater(rows) {
    override fun update(event: DatasetDeclaredEvent, message: EventMessage) {
        jdbc.fillDataset("runtime_dataset_binding_catalog", event)
    }
}

@Component
@Primary
@Transactional
class AccessValidationReferences(
    rows: AgentDatasetAccessValidationCatalogReadModelRepository,
    private val jdbc: JdbcTemplate,
) : DefaultAgentDatasetAccessValidationCatalogReadModelProjectionUpdater(rows) {
    override fun update(event: DatasetDeclaredEvent, message: EventMessage) {
        jdbc.fillDataset("agent_dataset_access_validation_catalog", event)
    }
}
