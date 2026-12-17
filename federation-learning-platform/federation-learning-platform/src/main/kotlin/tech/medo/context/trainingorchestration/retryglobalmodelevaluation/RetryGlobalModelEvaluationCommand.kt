package tech.medo.trainingorchestration.retryglobalmodelevaluation

import org.axonframework.messaging.commandhandling.annotation.Command
import org.axonframework.modelling.annotation.TargetEntityId
import tech.medo.trainingorchestration.traininground.TrainingRoundSelection
import java.util.UUID;


@Command
data class RetryGlobalModelEvaluationCommand(
    val trainingJobId: UUID,
    val roundId: UUID
) {

    @TargetEntityId
    val selection: TrainingRoundSelection = TrainingRoundSelection(roundId = roundId)



}
