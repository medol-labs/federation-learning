package tech.medo.infrastructure.secondary.references

import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.UUID
import org.axonframework.messaging.eventhandling.EventMessage
import org.springframework.context.annotation.Primary
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import org.springframework.jdbc.core.JdbcTemplate
import tech.medo.datasetgovernance.events.FeatureSchemaDefinedEvent
import tech.medo.federationmanagement.events.FederationCreatedEvent
import tech.medo.organizationmanagement.events.OrganizationRegisteredEvent
import tech.medo.runtimeprovisioning.events.RuntimeConnectionEstablishedEvent
import tech.medo.runtimeprovisioning.events.RuntimeInfrastructurePackageRegisteredEvent
import tech.medo.organizationmanagement.userorganizationmembershipdirectory.*
import tech.medo.runtimeprovisioning.runtimeinfrastructureaccessview.*
import tech.medo.runtimeprovisioning.runtimeinstallationguide.*
import tech.medo.runtimeprovisioning.runtimeinstallationplancatalog.*
import tech.medo.datasetgovernance.runtimedatasetmetadatacatalog.*
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.*
import tech.medo.infrastructure.secondary.trainingorchestration.StoppingPolicyProjectionUpdater

// Source events may arrive before or after the dependent projection. Only fill missing snapshots.
@Component
class ProjectionReferences(private val jdbc: JdbcTemplate) {
    fun organization(id: UUID?) = lookup("organization_directory", "organization_id", id, "organization_name")
    fun federation(id: UUID?) = lookup("federation_overview", "federation_id", id, "federation_name")
    fun schema(id: UUID?) = lookup("feature_schema_catalog", "feature_schema_id", id, "feature_domain, version")
    fun installation(id: UUID?) = lookup("runtime_infrastructure_package_catalog", "runtime_infrastructure_package_id", id, "package_name, package_version")

    private fun lookup(table: String, key: String, id: UUID?, columns: String): Map<String, Any>? =
        id?.let { jdbc.queryForList("select $columns from $table where $key = ?", it).singleOrNull() }

    internal fun fill(table: String, key: String, id: UUID, column: String, value: String) {
        if (value.isBlank()) return
        jdbc.update("update $table set $column = ? where $key = ? and ($column is null or trim($column) = '')", value, id)
    }

    fun connected(event: RuntimeConnectionEstablishedEvent, message: EventMessage) {
        val at = LocalDateTime.ofInstant(message.timestamp(), ZoneOffset.UTC)
        jdbc.update(
            """update runtime_installation_plan_catalog set runtime_agent_id = ?, last_connected_at = ?
               where runtime_infrastructure_id = ? and organization_id = ?
               and (runtime_agent_id is null or runtime_agent_id = ?) and (last_connected_at is null or last_connected_at < ?)""",
            event.runtimeAgentId, at, event.runtimeInfrastructureId, event.organizationId, event.runtimeAgentId, at,
        )
    }
}

@Component
@Primary
@Transactional
class UserOrganizationMembershipDirectoryReferences(
    rows: UserOrganizationMembershipDirectoryReadModelRepository,
    private val refs: ProjectionReferences,
) : DefaultUserOrganizationMembershipDirectoryReadModelProjectionUpdater(
    object : UserOrganizationMembershipDirectoryReadModelRepository by rows {
        override fun save(projection: UserOrganizationMembershipDirectoryReadModelProjection) {
            with(projection) {
                if (organizationName.isNullOrBlank()) {
                    refs.organization(organizationId)?.let {
                        if (organizationName.isNullOrBlank()) organizationName = it["organization_name"] as? String
                    }
                }
            }
            rows.save(projection)
        }
    },
) {
    override fun update(event: OrganizationRegisteredEvent, message: EventMessage) {
        refs.fill("user_organization_membership_directory", "organization_id", event.organizationId, "organization_name", event.organizationName)
    }
}

@Component
@Primary
@Transactional
class RuntimeInfrastructureAccessViewReferences(
    rows: RuntimeInfrastructureAccessViewReadModelRepository,
    private val refs: ProjectionReferences,
) : DefaultRuntimeInfrastructureAccessViewReadModelProjectionUpdater(
    object : RuntimeInfrastructureAccessViewReadModelRepository by rows {
        override fun save(projection: RuntimeInfrastructureAccessViewReadModelProjection) {
            with(projection) {
                if (organizationName.isNullOrBlank()) {
                    refs.organization(organizationId)?.let {
                        if (organizationName.isNullOrBlank()) organizationName = it["organization_name"] as? String
                    }
                }
                if (runtimeInfrastructurePackageName.isNullOrBlank() || runtimeInfrastructurePackageVersion.isNullOrBlank()) {
                    refs.installation(runtimeInfrastructurePackageId)?.let {
                        if (runtimeInfrastructurePackageName.isNullOrBlank()) runtimeInfrastructurePackageName = it["package_name"] as? String
                        if (runtimeInfrastructurePackageVersion.isNullOrBlank()) runtimeInfrastructurePackageVersion = it["package_version"] as? String
                    }
                }
            }
            rows.save(projection)
        }
    },
) {
    override fun update(event: OrganizationRegisteredEvent, message: EventMessage) {
        refs.fill("runtime_infrastructure_access_view", "organization_id", event.organizationId, "organization_name", event.organizationName)
    }

    override fun update(event: RuntimeInfrastructurePackageRegisteredEvent, message: EventMessage) {
        refs.fill("runtime_infrastructure_access_view", "runtime_infrastructure_package_id", event.runtimeInfrastructurePackageId, "runtime_infrastructure_package_name", event.packageName)
        refs.fill("runtime_infrastructure_access_view", "runtime_infrastructure_package_id", event.runtimeInfrastructurePackageId, "runtime_infrastructure_package_version", event.packageVersion)
    }
}

@Component
@Primary
@Transactional
class RuntimeInstallationGuideReferences(
    rows: RuntimeInstallationGuideReadModelRepository,
    private val refs: ProjectionReferences,
) : DefaultRuntimeInstallationGuideReadModelProjectionUpdater(
    object : RuntimeInstallationGuideReadModelRepository by rows {
        override fun save(projection: RuntimeInstallationGuideReadModelProjection) {
            with(projection) {
                if (organizationName.isNullOrBlank()) {
                    refs.organization(organizationId)?.let {
                        if (organizationName.isNullOrBlank()) organizationName = it["organization_name"] as? String
                    }
                }
                if (runtimeInfrastructurePackageName.isNullOrBlank() || runtimeInfrastructurePackageVersion.isNullOrBlank()) {
                    refs.installation(runtimeInfrastructurePackageId)?.let {
                        if (runtimeInfrastructurePackageName.isNullOrBlank()) runtimeInfrastructurePackageName = it["package_name"] as? String
                        if (runtimeInfrastructurePackageVersion.isNullOrBlank()) runtimeInfrastructurePackageVersion = it["package_version"] as? String
                    }
                }
            }
            rows.save(projection)
        }
    },
) {
    override fun update(event: OrganizationRegisteredEvent, message: EventMessage) {
        refs.fill("runtime_installation_guide", "organization_id", event.organizationId, "organization_name", event.organizationName)
    }

    override fun update(event: RuntimeInfrastructurePackageRegisteredEvent, message: EventMessage) {
        refs.fill("runtime_installation_guide", "runtime_infrastructure_package_id", event.runtimeInfrastructurePackageId, "runtime_infrastructure_package_name", event.packageName)
        refs.fill("runtime_installation_guide", "runtime_infrastructure_package_id", event.runtimeInfrastructurePackageId, "runtime_infrastructure_package_version", event.packageVersion)
    }
}

@Component
@Primary
@Transactional
class RuntimeInstallationPlanCatalogReferences(
    rows: RuntimeInstallationPlanCatalogReadModelRepository,
    private val refs: ProjectionReferences,
) : DefaultRuntimeInstallationPlanCatalogReadModelProjectionUpdater(
    object : RuntimeInstallationPlanCatalogReadModelRepository by rows {
        override fun save(projection: RuntimeInstallationPlanCatalogReadModelProjection) {
            with(projection) {
                if (organizationName.isNullOrBlank()) {
                    refs.organization(organizationId)?.let {
                        if (organizationName.isNullOrBlank()) organizationName = it["organization_name"] as? String
                    }
                }
                if (runtimeInfrastructurePackageName.isNullOrBlank() || runtimeInfrastructurePackageVersion.isNullOrBlank()) {
                    refs.installation(runtimeInfrastructurePackageId)?.let {
                        if (runtimeInfrastructurePackageName.isNullOrBlank()) runtimeInfrastructurePackageName = it["package_name"] as? String
                        if (runtimeInfrastructurePackageVersion.isNullOrBlank()) runtimeInfrastructurePackageVersion = it["package_version"] as? String
                    }
                }
            }
            rows.save(projection)
        }
    },
) {
    override fun update(event: OrganizationRegisteredEvent, message: EventMessage) {
        refs.fill("runtime_installation_plan_catalog", "organization_id", event.organizationId, "organization_name", event.organizationName)
    }

    override fun update(event: RuntimeInfrastructurePackageRegisteredEvent, message: EventMessage) {
        refs.fill("runtime_installation_plan_catalog", "runtime_infrastructure_package_id", event.runtimeInfrastructurePackageId, "runtime_infrastructure_package_name", event.packageName)
        refs.fill("runtime_installation_plan_catalog", "runtime_infrastructure_package_id", event.runtimeInfrastructurePackageId, "runtime_infrastructure_package_version", event.packageVersion)
    }

    override fun update(event: RuntimeConnectionEstablishedEvent, message: EventMessage) = refs.connected(event, message)
}

@Component
@Primary
@Transactional
class RuntimeDatasetMetadataCatalogReferences(
    rows: RuntimeDatasetMetadataCatalogReadModelRepository,
    private val refs: ProjectionReferences,
) : DefaultRuntimeDatasetMetadataCatalogReadModelProjectionUpdater(
    object : RuntimeDatasetMetadataCatalogReadModelRepository by rows {
        override fun save(projection: RuntimeDatasetMetadataCatalogReadModelProjection) {
            with(projection) {
                if (organizationName.isNullOrBlank()) {
                    refs.organization(organizationId)?.let {
                        if (organizationName.isNullOrBlank()) organizationName = it["organization_name"] as? String
                    }
                }
                if (featureDomain.isNullOrBlank() || featureSchemaVersion.isNullOrBlank()) {
                    refs.schema(featureSchemaId)?.let {
                        if (featureDomain.isNullOrBlank()) featureDomain = it["feature_domain"] as? String
                        if (featureSchemaVersion.isNullOrBlank()) featureSchemaVersion = it["version"] as? String
                    }
                }
            }
            rows.save(projection)
        }
    },
) {
    override fun update(event: OrganizationRegisteredEvent, message: EventMessage) {
        refs.fill("runtime_dataset_metadata_catalog", "organization_id", event.organizationId, "organization_name", event.organizationName)
    }

    override fun update(event: FeatureSchemaDefinedEvent, message: EventMessage) {
        refs.fill("runtime_dataset_metadata_catalog", "feature_schema_id", event.featureSchemaId, "feature_domain", event.featureDomain)
        refs.fill("runtime_dataset_metadata_catalog", "feature_schema_id", event.featureSchemaId, "feature_schema_version", event.version)
    }
}

@Component
@Primary
@Transactional
class TrainingRunConfigurationCatalogReferences(
    rows: TrainingRunConfigurationCatalogReadModelRepository,
    private val refs: ProjectionReferences,
) : StoppingPolicyProjectionUpdater(
    object : TrainingRunConfigurationCatalogReadModelRepository by rows {
        override fun save(projection: TrainingRunConfigurationCatalogReadModelProjection) {
            with(projection) {
                if (federationName.isNullOrBlank()) {
                    refs.federation(federationId)?.let {
                        if (federationName.isNullOrBlank()) federationName = it["federation_name"] as? String
                    }
                }
                if (featureDomain.isNullOrBlank() || featureSchemaVersion.isNullOrBlank()) {
                    refs.schema(featureSchemaId)?.let {
                        if (featureDomain.isNullOrBlank()) featureDomain = it["feature_domain"] as? String
                        if (featureSchemaVersion.isNullOrBlank()) featureSchemaVersion = it["version"] as? String
                    }
                }
            }
            rows.save(projection)
        }
    },
) {
    override fun update(event: FederationCreatedEvent, message: EventMessage) {
        refs.fill("training_run_configuration_catalog", "federation_id", event.federationId, "federation_name", event.federationName)
    }

    override fun update(event: FeatureSchemaDefinedEvent, message: EventMessage) {
        refs.fill("training_run_configuration_catalog", "feature_schema_id", event.featureSchemaId, "feature_domain", event.featureDomain)
        refs.fill("training_run_configuration_catalog", "feature_schema_id", event.featureSchemaId, "feature_schema_version", event.version)
    }
}
