package tech.medo.trainingorchestration.completetrainingjob

import tech.medo.trainingorchestration.events.TrainingRoundCompletedEvent
import tech.medo.trainingorchestration.completetrainingjob.CompleteTrainingJobCommand
import java.util.UUID;
import java.math.BigDecimal;
import org.axonframework.messaging.commandhandling.gateway.CommandGateway
import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.axonframework.messaging.core.annotation.Namespace
import org.springframework.stereotype.Component

@Namespace("automation-training-orchestration-complete-training-job")
@Component
class CompleteJobWhenTrainingStopCriteriaMetProcessor(private val commandGateway: CommandGateway) {
    @EventHandler
    fun on(event: TrainingRoundCompletedEvent): java.util.concurrent.CompletableFuture<*> =
        if (event.trainingStopped == true) {
            commandGateway.send(CompleteTrainingJobCommand(trainingJobId = event.trainingJobId, finalRoundId = event.roundId, finalModelId = event.bestModelId!!, finalModelArtifactDigest = event.bestCheckpointDigest!!, finalGlobalAccuracy = event.bestAccuracy!!, finalEvaluationReportId = event.bestEvaluationId!!, trainingJobObjective = event.trainingJobObjective, stopReason = event.stopReason)).resultMessage
        } else {
            java.util.concurrent.CompletableFuture.completedFuture(null)
        }
}
