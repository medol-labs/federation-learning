package tech.medo.fileupload.expirefile

import tech.medo.fileupload.uploadedfilecatalog.UploadedFileCatalogReadModelRepository
import tech.medo.fileupload.uploadedfilecatalog.UploadedFileCatalogReadModelCriteria
import tech.jhipster.service.filter.*
import tech.medo.fileupload.expirefile.ExpireFileCommand
import java.util.UUID;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.axonframework.messaging.commandhandling.gateway.CommandGateway
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class ExpireFileWhenRetentionElapsedProcessor(
    private val repository: UploadedFileCatalogReadModelRepository,
    private val commandGateway: CommandGateway
) {
    @Scheduled(fixedDelayString = "\${automation.expire-file-when-retention-elapsed.fixed-delay-ms:5000}")
    fun processTodo() {

        val criteria = UploadedFileCatalogReadModelCriteria().apply {
            expiresAt = RangeFilter<LocalDateTime>().apply {
                lessThanOrEqual = java.time.LocalDateTime.now(java.time.ZoneOffset.UTC)
                specified = true
            }
            fileId = StringFilter().apply {
                specified = true
            }
        }
        var pageable = PageRequest.of(0, 100, Sort.by("fileId"))
        val commands = mutableListOf<ExpireFileCommand>()
        do {
            val page = repository.findAllByCriteria(criteria, pageable)
            page.content.asSequence()
                .filter { todo -> ((todo.expiresAt?.let { !it.isAfter(java.time.LocalDateTime.now(java.time.ZoneOffset.UTC)) } == true) && (todo.state?.name == "Available")) && todo.fileId != null && todo.expiresAt != null }
                .mapTo(commands) { todo -> ExpireFileCommand(fileId = todo.fileId!!, expiredAt = todo.expiresAt!!, expirationReason = "Retention window elapsed.") }
            pageable = pageable.next()
        } while (page.hasNext())
        commands.forEach { commandGateway.send(it) }

    }
}
