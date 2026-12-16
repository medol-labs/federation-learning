package tech.medo.infrastructure.secondary.modelrepository.modelartifact

import org.junit.jupiter.api.Test
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.completehomomorphicaggregationsession.AggregationRuntimeProperties
import tech.medo.modelrepository.events.ModelArtifactRegisteredEvent
import java.util.UUID

class ModelArtifactFileReferenceHandlerTest {
    @Test
    fun referencesOnlyManagedUploadsAtConfiguredSupport() {
        val builder = RestClient.builder()
        val server = MockRestServiceServer.bindTo(builder).build()
        val handler = ModelArtifactFileReferenceHandler(builder, AggregationRuntimeProperties(supportEndpoint = "http://support"))
        val file = UUID.randomUUID()
        val model = UUID.randomUUID()
        val event = ModelArtifactRegisteredEvent(model, "sample", "plugin", "v1", null, "UPLOAD",
            "file://$file", "sample", "JSON", "digest", null, null)
        for (command in listOf("RegisterModelArtifact", "RegisterFederatedModelArtifact")) {
            server.expect(requestTo("http://support/uploadedfile/markfilereferenced"))
                .andExpect(jsonPath("$.fileId").value(file.toString()))
                .andExpect(jsonPath("$.referencedByCommandId").value(model.toString()))
                .andExpect(jsonPath("$.referencedByCommand").value(command))
                .andRespond(withSuccess())
        }
        handler.on(event.copy(sourceType = "BUILT_IN"))
        handler.on(event)
        handler.reference(model, "https://public.example/api/files/$file/content", "RegisterFederatedModelArtifact")
        server.verify()
    }
}
