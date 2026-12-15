package tech.medo.infrastructure.secondary.runtimeprovisioning.runtimeagentendpointcatalog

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
    override fun resolveConnectedEndpoint(runtimeId: UUID): String? {
        val identity = runtimeIdentityRepository.findByIdWithAccessPolicy(runtimeId) ?: return null
        if (!identity.identityStatus.equals("Active", ignoreCase = true) || identity.revokedAt != null) return null
        val agentId = identity.runtimeAgentId ?: return null
        val endpoint = repository.findByRuntimeAgentId(agentId) ?: return null
        if (endpoint.connectionStatus != STATUS_CONNECTED) return null
        // A connection may arrive before activation, but never reuse another runtime's binding.
        if (endpoint.runtimeId != null && endpoint.runtimeId != runtimeId) return null
        if (endpoint.organizationId != identity.organizationId ||
            endpoint.runtimeInfrastructureId != identity.runtimeInfrastructureId) return null
        return endpoint.connectedEndpoint()
    }

    private fun RuntimeAgentEndpointCatalogEntity.connectedEndpoint(): String? =
        runtimeAgentEndpoint
            ?.trim()
            ?.takeIf { it.isNotBlank() }

    private companion object {
        private const val STATUS_CONNECTED = "Connected"
    }
}
