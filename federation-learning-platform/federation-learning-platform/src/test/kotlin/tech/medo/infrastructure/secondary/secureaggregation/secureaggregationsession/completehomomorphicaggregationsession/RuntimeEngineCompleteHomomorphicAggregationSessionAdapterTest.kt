package tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.completehomomorphicaggregationsession

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tech.medo.secureaggregation.completehomomorphicaggregationsession.CompleteHomomorphicAggregationSessionInput
import tech.medo.secureaggregation.completehomomorphicaggregationsession.CompleteHomomorphicAggregationSessionResult
import java.math.BigDecimal
import java.util.UUID

class RuntimeEngineCompleteHomomorphicAggregationSessionAdapterTest {
    @Test
    fun uploadsOnlyTheFinalizedModel(@org.junit.jupiter.api.io.TempDir directory: java.nio.file.Path) {
        val fileUploadClient = FakeAggregatedModelFileUploadClient()
        val custody = org.mockito.Mockito.mock(tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.preparehomomorphicencryptioncontext.SessionCustodyClient::class.java)
        val adapter = RuntimeEngineCompleteHomomorphicAggregationSessionAdapter(
            fileUploadClient, AggregationRuntimeProperties(supportEndpoint = "http://support"), directory.toString(), ObjectMapper(), custody
        )
        val bytes = byteArrayOf(80, 75, 3, 4)
        val digest = java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        val session = directory.resolve("11111111-1111-4111-8111-111111111111")
        java.nio.file.Files.createDirectory(session)
        java.nio.file.Files.write(session.resolve("model.pt"), bytes)
        java.nio.file.Files.writeString(session.resolve("receipt.json"),
            """{"roundId":"55555555-5555-4555-8555-555555555555","sessionId":"11111111-1111-4111-8111-111111111111","format":"PYTORCH_STATE_DICT","artifactType":"DECRYPTED_GLOBAL_MODEL","sha256":"$digest"}""")
        val aggregatedModelId = UUID.fromString("66666666-6666-4666-8666-666666666666")
        val input = CompleteHomomorphicAggregationSessionInput(
                secureAggregationSessionId = UUID.fromString("11111111-1111-4111-8111-111111111111"),
                trainingJobId = UUID.fromString("22222222-2222-4222-8222-222222222222"),
                trainingRunConfigurationId = UUID.fromString("33333333-3333-4333-8333-333333333333"),
                trainingJobObjective = "Train fraud detection model",
                featureSchemaId = UUID.fromString("44444444-4444-4444-8444-444444444444"),
                roundId = UUID.fromString("55555555-5555-4555-8555-555555555555"),
                roundNumber = 1,
                maxRounds = 3,
                minimumAccuracy = BigDecimal("0.90"),
                modelPlugin = "SKLEARN_LOGISTIC_REGRESSION",
                aggregatedModelId = aggregatedModelId,
                encryptedUpdateArtifactRefs = listOf(
                    "http://support/api/files/update-a/content",
                    "http://support/api/files/update-b/content"
                )
            )
        org.mockito.Mockito.`when`(custody.complete(input.secureAggregationSessionId)).thenReturn(digest)
        val result = adapter.execute(input)

        assertTrue(result is CompleteHomomorphicAggregationSessionResult.Succeeded)
        result as CompleteHomomorphicAggregationSessionResult.Succeeded
        assertEquals(bytes.toList(), fileUploadClient.uploadedContent?.toList())
        assertEquals(aggregatedModelId, fileUploadClient.uploadedFileId)
        assertEquals("http://support/api/files/$aggregatedModelId/content", result.aggregatedModelArtifactUri)
        assertEquals("FEDERATED_TRAINING", result.modelSourceType)
        assertEquals("round-1", result.aggregatedModelVersion)
        fileUploadClient.uploadedContent = null
        java.nio.file.Files.write(session.resolve("model.pt"), byteArrayOf(0))
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException::class.java) { adapter.execute(input) }
        org.junit.jupiter.api.Assertions.assertNull(fileUploadClient.uploadedContent)

        val missing = org.springframework.web.client.HttpClientErrorException.create(
            org.springframework.http.HttpStatus.NOT_FOUND, "Not Found", null, null, null
        )
        org.mockito.Mockito.`when`(custody.complete(input.secureAggregationSessionId)).thenThrow(missing)
        val legacy = input.copy(encryptedUpdateArtifactRefs = listOf("http://support/api/files/${UUID.randomUUID()}/content"))
        org.junit.jupiter.api.Assertions.assertThrows(missing.javaClass) { adapter.execute(legacy) }
        val recovery = RuntimeEngineCompleteHomomorphicAggregationSessionAdapter(
            fileUploadClient, AggregationRuntimeProperties(), directory.toString(), ObjectMapper(), custody,
            input.secureAggregationSessionId.toString()
        )
        assertTrue(recovery.execute(legacy) is CompleteHomomorphicAggregationSessionResult.Rejected)
        org.junit.jupiter.api.Assertions.assertThrows(missing.javaClass) {
            recovery.execute(input.copy(encryptedUpdateArtifactRefs = listOf("custody://sessions/${input.secureAggregationSessionId}/updates/${UUID.randomUUID()}")))
        }
        org.junit.jupiter.api.Assertions.assertNull(fileUploadClient.uploadedContent)
    }
}

private class FakeAggregatedModelFileUploadClient : AggregatedModelFileUploadClient {
    var uploadedFileId: UUID? = null
    var uploadedContent: ByteArray? = null

    override fun upload(
        supportEndpoint: String,
        internalToken: String,
        fileId: UUID,
        fileName: String,
        contentType: String,
        content: ByteArray
    ): UploadedAggregatedModelFile {
        uploadedFileId = fileId
        uploadedContent = content
        return UploadedAggregatedModelFile(
            fileId = fileId,
            fileLocation = "$supportEndpoint/api/files/$fileId/content",
            originalFileName = fileName,
            contentType = contentType,
            sizeBytes = content.size.toLong(),
            checksum = java.security.MessageDigest.getInstance("SHA-256").digest(content).joinToString("") { "%02x".format(it) }
        )
    }
}
