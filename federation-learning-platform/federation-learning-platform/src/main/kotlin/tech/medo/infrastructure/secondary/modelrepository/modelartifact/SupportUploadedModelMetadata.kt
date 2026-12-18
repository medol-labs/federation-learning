package tech.medo.infrastructure.secondary.modelrepository.modelartifact

import java.security.MessageDigest
import java.util.HexFormat
import java.util.UUID
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import tech.medo.domain.modelrepository.registermodelartifact.UploadedModelMetadata
import tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.completehomomorphicaggregationsession.AggregationRuntimeProperties

@Component
class SupportUploadedModelMetadata(builder: RestClient.Builder, private val properties: AggregationRuntimeProperties) : UploadedModelMetadata {
    private val client = builder.baseUrl(properties.supportEndpoint.trimEnd('/')).build()

    override fun read(id: UUID): UploadedModelMetadata.File {
        val bytes = checkNotNull(client.get().uri("/api/files/$id/content")
            .header("X-MEDOL-INTERNAL-TOKEN", properties.internalToken).retrieve().body(ByteArray::class.java))
        require(bytes.isNotEmpty()) { "Empty model file: $id" }
        return UploadedModelMetadata.File(bytes.size, HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)))
    }
}
