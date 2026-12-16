package tech.medo.domain.fileupload.markfilereferenced

import org.springframework.stereotype.Component
import tech.medo.fileupload.domain.states.UploadedFileStateEnum
import tech.medo.fileupload.markfilereferenced.MarkFileReferencedCommand
import tech.medo.fileupload.markfilereferenced.MarkFileReferencedDecision
import tech.medo.fileupload.uploadedfile.UploadedFileState

@Component
class MarkFileReferencedDecisionComponent : MarkFileReferencedDecision {
    override fun decide(command: MarkFileReferencedCommand, state: UploadedFileState): List<Any> {
        // Delivery can be retried after Support has already committed the reference.
        if (state.currentState == UploadedFileStateEnum.Referenced &&
            command.fileId == state.fileId && command.referencedByCommandId != null &&
            command.referencedByCommandId == state.referencedByCommandId &&
            command.referencedByContext == state.referencedByContext &&
            command.referencedByCommand == state.referencedByCommand
        ) return emptyList()
        return super.decide(command, state)
    }
}
