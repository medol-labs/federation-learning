package tech.medo.trainingorchestration.submitglobalmodelevaluation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tech.medo.trainingorchestration.submitglobalmodelevaluation.SubmitGlobalModelEvaluationCommand
import tech.medo.trainingorchestration.events.GlobalModelUpdatedEvent
import tech.medo.trainingorchestration.events.GlobalModelEvaluationSubmittedEvent
import tech.medo.trainingorchestration.events.GlobalModelEvaluationFailedEvent
import tech.medo.trainingorchestration.traininground.TrainingRoundState
import tech.medo.trainingorchestration.submitglobalmodelevaluation.SubmitGlobalModelEvaluationResult
import java.util.UUID
import java.math.BigDecimal
import tech.medo.trainingorchestration.domain.types.GlobalEvaluationMetrics
import java.time.LocalDateTime

class SubmitGlobalModelEvaluationDecisionTest {
    @Test
    fun Evaluationsucceeded() {
        val state = TrainingRoundState()
        state.evolve(
            GlobalModelUpdatedEvent(
            trainingJobId = java.util.UUID.randomUUID(),
            trainingRunConfigurationId = java.util.UUID.randomUUID(),
            trainingJobObjective = "",
            featureSchemaId = java.util.UUID.randomUUID(),
            roundId = java.util.UUID.randomUUID(),
            roundNumber = 0,
            maxRounds = 0,
            minimumAccuracy = java.math.BigDecimal.ZERO,
            secureAggregationSessionId = null,
            modelPlugin = "",
            aggregatedModelId = java.util.UUID.randomUUID(),
            aggregatedModelName = "",
            aggregatedModelVersion = "",
            aggregatedModelDescription = null,
            modelSourceType = "",
            aggregatedModelArtifactUri = "",
            aggregatedModelRegistryRef = "",
            modelFormat = "",
            modelArtifactDigest = "",
            aggregatedModelSignatureUri = null,
            aggregatedModelSizeBytes = null
            )
        )

        val command = SubmitGlobalModelEvaluationCommand(
            trainingJobId = java.util.UUID.randomUUID(),
            trainingRunConfigurationId = java.util.UUID.randomUUID(),
            trainingJobObjective = "",
            featureSchemaId = java.util.UUID.randomUUID(),
            roundId = java.util.UUID.randomUUID(),
            roundNumber = 0,
            maxRounds = 0,
            minimumAccuracy = java.math.BigDecimal.ZERO,
            aggregatedModelId = java.util.UUID.randomUUID(),
            modelPlugin = "",
            aggregatedModelArtifactUri = "",
            aggregatedModelRegistryRef = "",
            modelFormat = "",
            modelArtifactDigest = "",
            aggregatedModelSignatureUri = null
        )

        val events = (object : SubmitGlobalModelEvaluationDecision {}).decide(
            command,
            state = state,
            portResult = SubmitGlobalModelEvaluationResult.Succeeded(
                globalAccuracy = java.math.BigDecimal.ZERO,
                globalFairnessScore = null,
                validationDatasetVersion = "",
                validationDatasetDigest = "",
                evaluatedSampleCount = 0,
                evaluationTaskType = null,
                evaluationMetrics = null,
                truePositiveCount = null,
                trueNegativeCount = null,
                falsePositiveCount = null,
                falseNegativeCount = null
            ),
            now = LocalDateTime.parse("2026-01-01T00:00:00")
        )

        val event = events.filterIsInstance<GlobalModelEvaluationSubmittedEvent>().single()
        assertEquals(command.trainingJobId, event.trainingJobId)
        assertEquals(command.trainingRunConfigurationId, event.trainingRunConfigurationId)
        assertEquals(command.trainingJobObjective, event.trainingJobObjective)
        assertEquals(command.featureSchemaId, event.featureSchemaId)
        assertEquals(command.roundId, event.roundId)
        assertEquals(command.roundNumber, event.roundNumber)
        assertEquals(command.maxRounds, event.maxRounds)
        assertEquals(command.minimumAccuracy, event.minimumAccuracy)
        assertEquals(command.aggregatedModelId, event.aggregatedModelId)
        assertEquals(command.modelPlugin, event.modelPlugin)
        assertEquals(command.aggregatedModelArtifactUri, event.aggregatedModelArtifactUri)
        assertEquals(command.aggregatedModelRegistryRef, event.aggregatedModelRegistryRef)
        assertEquals(command.modelFormat, event.modelFormat)
        assertEquals(command.modelArtifactDigest, event.modelArtifactDigest)
        assertEquals(command.aggregatedModelSignatureUri, event.aggregatedModelSignatureUri)
    }

    @Test
    fun Evaluationunavailable() {
        val state = TrainingRoundState()
        state.evolve(
            GlobalModelUpdatedEvent(
            trainingJobId = java.util.UUID.randomUUID(),
            trainingRunConfigurationId = java.util.UUID.randomUUID(),
            trainingJobObjective = "",
            featureSchemaId = java.util.UUID.randomUUID(),
            roundId = java.util.UUID.randomUUID(),
            roundNumber = 0,
            maxRounds = 0,
            minimumAccuracy = java.math.BigDecimal.ZERO,
            secureAggregationSessionId = null,
            modelPlugin = "",
            aggregatedModelId = java.util.UUID.randomUUID(),
            aggregatedModelName = "",
            aggregatedModelVersion = "",
            aggregatedModelDescription = null,
            modelSourceType = "",
            aggregatedModelArtifactUri = "",
            aggregatedModelRegistryRef = "",
            modelFormat = "",
            modelArtifactDigest = "",
            aggregatedModelSignatureUri = null,
            aggregatedModelSizeBytes = null
            )
        )

        val command = SubmitGlobalModelEvaluationCommand(
            trainingJobId = java.util.UUID.randomUUID(),
            trainingRunConfigurationId = java.util.UUID.randomUUID(),
            trainingJobObjective = "",
            featureSchemaId = java.util.UUID.randomUUID(),
            roundId = java.util.UUID.randomUUID(),
            roundNumber = 0,
            maxRounds = 0,
            minimumAccuracy = java.math.BigDecimal.ZERO,
            aggregatedModelId = java.util.UUID.randomUUID(),
            modelPlugin = "",
            aggregatedModelArtifactUri = "",
            aggregatedModelRegistryRef = "",
            modelFormat = "",
            modelArtifactDigest = "",
            aggregatedModelSignatureUri = null
        )

        val events = (object : SubmitGlobalModelEvaluationDecision {}).decide(
            command,
            state = state,
            portResult = SubmitGlobalModelEvaluationResult.Rejected(
                evaluationFailures = 0,
                evaluationRetryAllowed = false,
                failureReason = ""
            ),
            now = LocalDateTime.parse("2026-01-01T00:00:00")
        )

        val event = events.filterIsInstance<GlobalModelEvaluationFailedEvent>().single()
        assertEquals(command.trainingJobId, event.trainingJobId)
        assertEquals(command.roundId, event.roundId)
    }
}
