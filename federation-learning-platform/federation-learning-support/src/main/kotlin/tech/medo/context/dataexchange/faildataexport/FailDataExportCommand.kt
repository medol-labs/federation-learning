package tech.medo.dataexchange.faildataexport

import org.axonframework.messaging.commandhandling.annotation.Command
import org.axonframework.modelling.annotation.TargetEntityId
import tech.medo.dataexchange.dataexportjob.DataExportJobSelection
import java.util.UUID;


@Command
data class FailDataExportCommand(
    val dataExportJobId: UUID,
    val errorMessage: String,
    val status: String
) {

    @TargetEntityId
    val selection: DataExportJobSelection = DataExportJobSelection(dataExportJobId = dataExportJobId)



}
