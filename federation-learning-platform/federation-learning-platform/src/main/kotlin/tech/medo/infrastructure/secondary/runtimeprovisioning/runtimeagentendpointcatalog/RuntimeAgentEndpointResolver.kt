package tech.medo.infrastructure.secondary.runtimeprovisioning.runtimeagentendpointcatalog

import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Component
import tech.medo.runtimegovernance.runtimeidentitycatalog.RuntimeIdentityCatalogReadModelRepository
import java.util.UUID

interface RuntimeAgentEndpointResolver {
    fun resolveConnectedEndpoint(runtimeId: UUID): String?
}

@Component
class JpaRuntimeAgentEndpointResolver(
    private val repository: RuntimeAgentEndpointCatalogRepository,
    private val runtimeIdentityRepository: RuntimeIdentityCatalogReadModelRepository
) : RuntimeAgentEndpointResolver {
    override fun resolveConnectedEndpoint(runtimeId: UUID): String? =
        repository
            .findUsableEndpoints(runtimeId, STATUS_CONNECTED, PageRequest.of(0, 1))
            .firstOrNull()
            ?: resolveByRuntimeIdentity(runtimeId)

    private fun resolveByRuntimeIdentity(runtimeId: UUID): String? {
        val runtimeAgentId = runtimeIdentityRepository.findByIdWithAccessPolicy(runtimeId)?.runtimeAgentId ?: return null
        return repository
            .findByRuntimeAgentId(runtimeAgentId)
            ?.takeIf { it.connectionStatus == STATUS_CONNECTED }
            ?.connectedEndpoint()
    }

    private fun RuntimeAgentEndpointCatalogEntity.connectedEndpoint(): String? =
        runtimeAgentEndpoint
            ?.trim()
            ?.takeIf { it.isNotBlank() }

    private companion object {
        private const val STATUS_CONNECTED = "Connected"
    }
}
