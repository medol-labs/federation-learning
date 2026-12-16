package tech.medo.infrastructure.secondary.modelrepository.modelartifact

import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.completehomomorphicaggregationsession.AggregationRuntimeProperties
import tech.medo.modelrepository.events.FederatedModelArtifactRegisteredEvent
import tech.medo.modelrepository.events.ModelArtifactRegisteredEvent
import tech.medo.modelrepository.events.PersonalizedModelArtifactRegisteredEvent
import java.net.URI
import java.util.UUID

@Component
class ModelArtifactFileReferenceHandler(builder: RestClient.Builder, properties: AggregationRuntimeProperties) {
    private val support = builder.baseUrl(properties.supportEndpoint.trimEnd('/')).build()

    @EventHandler
    fun on(event: ModelArtifactRegisteredEvent) {
        if (!event.sourceType.equals("BUILT_IN", ignoreCase = true)) {
            reference(event.modelId, event.modelArtifactUri, "RegisterModelArtifact")
        }
    }

    @EventHandler
    fun on(event: FederatedModelArtifactRegisteredEvent) {
        reference(event.modelId, event.modelArtifactUri, "RegisterFederatedModelArtifact")
    }

    @EventHandler
    fun on(event: PersonalizedModelArtifactRegisteredEvent) {
        if (event.personalizedModelStorageLocation == "PLATFORM_MANAGED") {
            reference(event.modelId, event.platformManagedArtifactRef ?: event.modelArtifactUri, "RegisterPersonalizedModelArtifact")
        }
    }

    internal fun reference(modelId: UUID, artifact: String, command: String) {
        // Registration stores file://<id> or a Support content URL. Never send a request to the event URL.
        val fileId = when {
            artifact.startsWith("file://") -> UUID.fromString(artifact.removePrefix("file://"))
            else -> {
                val path = URI.create(artifact).path ?: return
                val id = Regex("""(?:.*/)?api/files/([^/]+)/content""").matchEntire(path)?.groupValues?.get(1) ?: return
                UUID.fromString(id)
            }
        }
        support.post().uri("/uploadedfile/markfilereferenced")
            .body(mapOf(
                "fileId" to fileId,
                "referencedByContext" to "ModelRepository",
                "referencedByCommand" to command,
                "referencedByCommandId" to modelId,
            ))
            .retrieve().toBodilessEntity()
    }
}
