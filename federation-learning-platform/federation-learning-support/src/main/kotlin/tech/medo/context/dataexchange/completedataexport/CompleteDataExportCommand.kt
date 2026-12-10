package tech.medo.dataexchange.completedataexport

import org.axonframework.messaging.commandhandling.annotation.Command
import org.axonframework.modelling.annotation.TargetEntityId
import tech.medo.dataexchange.dataexportjob.DataExportJobSelection
import java.util.UUID;


@Command
data class CompleteDataExportCommand(
    val dataExportJobId: UUID,
    val fileName: String,
    val filePath: String,
    val downloadUri: String,
    val rowCount: Long,
    val status: String
) {

    @TargetEntityId
    val selection: DataExportJobSelection = DataExportJobSelection(dataExportJobId = dataExportJobId)



}
