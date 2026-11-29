package tech.medo.infrastructure.secondary.runtimeprovisioning.runtimeagentendpointcatalog

import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface RuntimeAgentEndpointCatalogRepository : JpaRepository<RuntimeAgentEndpointCatalogEntity, UUID> {
    fun findByRuntimeAgentId(runtimeAgentId: UUID): RuntimeAgentEndpointCatalogEntity?
    fun findByRuntimeInfrastructureId(runtimeInfrastructureId: UUID): RuntimeAgentEndpointCatalogEntity?
    @Query("""
        select trim(endpoint.runtimeAgentEndpoint) from RuntimeAgentEndpointCatalogEntity endpoint
        where endpoint.runtimeId = :runtimeId and endpoint.connectionStatus = :connectionStatus
          and trim(endpoint.runtimeAgentEndpoint) <> ''
        order by case when endpoint.connectedAt is null then 1 else 0 end,
                 endpoint.connectedAt desc, endpoint.runtimeAgentId
    """)
    fun findUsableEndpoints(
        @Param("runtimeId") runtimeId: UUID,
        @Param("connectionStatus") connectionStatus: String,
        pageable: Pageable,
    ): List<String>

    fun findFirstByRuntimeIdAndConnectionStatusOrderByConnectedAtDesc(
        runtimeId: UUID,
        connectionStatus: String
    ): RuntimeAgentEndpointCatalogEntity?
}
