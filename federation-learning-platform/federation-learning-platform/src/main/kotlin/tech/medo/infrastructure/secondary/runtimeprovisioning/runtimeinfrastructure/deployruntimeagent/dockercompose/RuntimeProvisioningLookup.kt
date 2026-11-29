package tech.medo.infrastructure.secondary.runtimeprovisioning.runtimeinfrastructure.deployruntimeagent.dockercompose

import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import tech.jhipster.service.filter.StringFilter
import org.springframework.stereotype.Component
import tech.medo.runtimeprovisioning.runtimeinfrastructurepackagecatalog.RuntimeInfrastructurePackageCatalogReadModel
import tech.medo.runtimeprovisioning.runtimeinfrastructurepackagecatalog.RuntimeInfrastructurePackageCatalogReadModelRepository
import tech.medo.runtimeprovisioning.runtimeinstallationplancatalog.RuntimeInstallationPlanCatalogReadModel
import tech.medo.runtimeprovisioning.runtimeinstallationplancatalog.RuntimeInstallationPlanCatalogReadModelCriteria
import tech.medo.runtimeprovisioning.runtimeinstallationplancatalog.RuntimeInstallationPlanCatalogReadModelRepository
import java.util.UUID

@Component
class RuntimeProvisioningLookup(
    private val plans: RuntimeInstallationPlanCatalogReadModelRepository,
    private val packages: RuntimeInfrastructurePackageCatalogReadModelRepository
) {
    fun findPlanByRuntimeInfrastructureId(runtimeInfrastructureId: UUID): RuntimeInstallationPlanCatalogReadModel? =
        plans.findAllByCriteria(
            RuntimeInstallationPlanCatalogReadModelCriteria().apply {
                this.runtimeInfrastructureId = StringFilter().apply { equals = runtimeInfrastructureId.toString() }
            },
            PageRequest.of(0, 1, Sort.by("runtimeInstallationPlanId")),
        ).content.firstOrNull()

    fun findPackage(plan: RuntimeInstallationPlanCatalogReadModel): RuntimeInfrastructurePackageCatalogReadModel? =
        plan.runtimeInfrastructurePackageId?.let { packages.findById(it) }

    fun isDockerComposeRuntimeInfrastructure(
        runtimeInfrastructureId: UUID,
        properties: DockerComposeRuntimeInfrastructureProperties
    ): Boolean? {
        val plan = findPlanByRuntimeInfrastructureId(runtimeInfrastructureId) ?: return null
        val runtimePackage = findPackage(plan) ?: return null
        return properties.supportedEnvironmentTypes.any {
            it.equals(runtimePackage.runtimeEnvironmentType, ignoreCase = true)
        }
    }
}
