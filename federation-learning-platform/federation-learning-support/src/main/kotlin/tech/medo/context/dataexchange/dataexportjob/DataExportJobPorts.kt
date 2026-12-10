package tech.medo.dataexchange.dataexportjob

import tech.medo.dataexchange.dataexportjob.RequestDataExportCommand
import tech.medo.dataexchange.markdataexportprocessing.MarkDataExportProcessingCommand
import tech.medo.dataexchange.completedataexport.CompleteDataExportCommand
import tech.medo.dataexchange.faildataexport.FailDataExportCommand
import org.axonframework.messaging.commandhandling.gateway.CommandGateway
import org.axonframework.messaging.core.Metadata
import org.springframework.stereotype.Component
import tech.medo.shared.application.export.DataExportJobLifecyclePort
import tech.medo.shared.application.export.DataExportJobRequestMessage
import tech.medo.shared.application.export.DataExportJobRequestPort
import tech.medo.shared.application.metadata.MetadataKeys
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.UUID

@Component
class AxonDataExportJobRequestPort(
    private val commandGateway: CommandGateway
) : DataExportJobRequestPort {
    private val metadata: Metadata = Metadata.from(mapOf(MetadataKeys.DEPLOYMENT_NAME to DEPLOYMENT_NAME))

    override fun request(message: DataExportJobRequestMessage) {
        commandGateway.send(
            RequestDataExportCommand(
                dataExportJobId = message.dataExportJobId,
                resourceName = message.resourceName,
                criteriaJson = message.criteriaJson,
                sortJson = message.sortJson,
                columnsJson = message.columnsJson,
                requestedLocale = message.requestedLocale,
                requestedAt = LocalDateTime.ofInstant(message.requestedAt, ZoneOffset.UTC),
                snapshotUpperBound = LocalDateTime.ofInstant(message.snapshotUpperBound, ZoneOffset.UTC),
                requestHash = message.requestHash,
                fileName = message.fileName,
                status = DataExportJobStatus.REQUESTED
            ),
            message.requestedBy?.let { Metadata.from(mapOf(MetadataKeys.DEPLOYMENT_NAME to DEPLOYMENT_NAME, MetadataKeys.USER_ID to it)) } ?: metadata
        ).resultMessage.toCompletableFuture().join()
    }

    companion object {
        const val DEPLOYMENT_NAME = "federation-learning-support"
    }
}

@Component
class AxonDataExportJobLifecyclePort(
    private val commandGateway: CommandGateway
) : DataExportJobLifecyclePort {
    private val metadata: Metadata = Metadata.from(mapOf(MetadataKeys.DEPLOYMENT_NAME to AxonDataExportJobRequestPort.DEPLOYMENT_NAME))

    override fun markProcessing(dataExportJobId: UUID) {
        commandGateway.send(MarkDataExportProcessingCommand(dataExportJobId, DataExportJobStatus.PROCESSING), metadata).resultMessage.toCompletableFuture().join()
    }

    override fun complete(dataExportJobId: UUID, fileName: String, filePath: String, rowCount: Long) {
        val encodedFilePath = URLEncoder.encode(filePath, StandardCharsets.UTF_8).replace("+", "%20")
        val encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20")
        val downloadUri = "/data-export/jobs/download?filePath=$encodedFilePath&fileName=$encodedFileName"
        commandGateway.send(CompleteDataExportCommand(dataExportJobId, fileName, filePath, downloadUri, rowCount, DataExportJobStatus.COMPLETED), metadata).resultMessage.toCompletableFuture().join()
    }

    override fun fail(dataExportJobId: UUID, errorMessage: String) {
        commandGateway.send(FailDataExportCommand(dataExportJobId, errorMessage, DataExportJobStatus.FAILED), metadata).resultMessage.toCompletableFuture().join()
    }
}

object DataExportJobStatus {
    const val REQUESTED = "REQUESTED"
    const val PROCESSING = "PROCESSING"
    const val COMPLETED = "COMPLETED"
    const val FAILED = "FAILED"
}
