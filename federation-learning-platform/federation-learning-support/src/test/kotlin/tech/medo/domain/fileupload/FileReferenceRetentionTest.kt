package tech.medo.domain.fileupload

import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tech.medo.domain.fileupload.expirefile.ExpireFileDecisionComponent
import tech.medo.domain.fileupload.markfilereferenced.MarkFileReferencedDecisionComponent
import tech.medo.fileupload.domain.states.UploadedFileStateEnum
import tech.medo.fileupload.events.FileReferencedEvent
import tech.medo.fileupload.expirefile.ExpireFileCommand
import tech.medo.fileupload.markfilereferenced.MarkFileReferencedCommand
import tech.medo.fileupload.uploadedfile.UploadedFileState
import tech.medo.shared.domain.CommandRejectedException
import org.mockito.Mockito
import org.springframework.web.server.ResponseStatusException
import tech.medo.fileupload.uploadedfilecatalog.UploadedFileCatalogReadModelProjection
import tech.medo.fileupload.uploadedfilecatalog.UploadedFileCatalogReadModelRepository
import tech.medo.infrastructure.secondary.fileupload.uploadedfile.storage.StoredFileContentResource
import tech.medo.infrastructure.secondary.fileupload.uploadedfile.storage.UploadedFileStorage
import java.time.LocalDateTime
import java.util.UUID

class FileReferenceRetentionTest {
    @Test
    fun replayDoesNotDuplicateReferenceAndStaleExpiryCannotInvalidateIt() {
        val id = UUID.randomUUID()
        val state = UploadedFileState().apply { fileId = id; currentState = UploadedFileStateEnum.Available }
        val command = MarkFileReferencedCommand(id, "ModelRepository", "RegisterModelArtifact", UUID.randomUUID())
        val mark = MarkFileReferencedDecisionComponent()
        state.evolve(mark.decide(command, state).single() as FileReferencedEvent)
        assertTrue(mark.decide(command, state).isEmpty())
        assertThrows(CommandRejectedException::class.java) {
            mark.decide(command.copy(referencedByCommandId = UUID.randomUUID()), state)
        }
        assertThrows(CommandRejectedException::class.java) {
            ExpireFileDecisionComponent().decide(ExpireFileCommand(id, LocalDateTime.MIN, "elapsed"), state)
        }
    }

    @Test
    fun contentEndpointChecksCatalogBeforeOpeningBytes() {
        val id = UUID.randomUUID()
        val catalog = Mockito.mock(UploadedFileCatalogReadModelRepository::class.java)
        val storage = Mockito.mock(UploadedFileStorage::class.java)
        val endpoint = StoredFileContentResource(storage, catalog)
        val row = UploadedFileCatalogReadModelProjection().apply { fileId = id }
        Mockito.`when`(catalog.findProjectionById(id)).thenReturn(row)
        for (state in listOf(null, UploadedFileStateEnum.Expired, UploadedFileStateEnum.Discarded)) {
            row.state = state
            assertThrows(ResponseStatusException::class.java) { endpoint.download(id) }
        }
        Mockito.verifyNoInteractions(storage)
    }
}
