package tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.completehomomorphicaggregationsession

import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import java.net.URI

interface AggregatedModelUpdateArtifactClient {
    fun download(supportEndpoint: String, artifactRef: String): ByteArray
}

@Component
class RestClientAggregatedModelUpdateArtifactClient(
    restClientBuilder: RestClient.Builder,
    private val properties: AggregationRuntimeProperties
) : AggregatedModelUpdateArtifactClient {
    private val restClient = restClientBuilder.build()

    override fun download(supportEndpoint: String, artifactRef: String): ByteArray =
        requireNotNull(
            restClient.get()
                .uri(resolveArtifactUri(supportEndpoint, artifactRef))
                .header("X-MEDOL-INTERNAL-TOKEN", properties.internalToken)
                .retrieve()
                .body(ByteArray::class.java)
        ) { "Support returned an empty model update artifact for $artifactRef." }

    private fun resolveArtifactUri(supportEndpoint: String, artifactRef: String): URI {
        val ref = URI.create(artifactRef)
        val fileId = ref.path.substringAfterLast("/api/files/").substringBefore('/')
        java.util.UUID.fromString(fileId)
        require(ref.path.endsWith("/api/files/$fileId/content")) { "Expected a managed update artifact URI." }
        return URI.create("${supportEndpoint.trimEnd('/')}/api/files/$fileId/content")
    }
}
