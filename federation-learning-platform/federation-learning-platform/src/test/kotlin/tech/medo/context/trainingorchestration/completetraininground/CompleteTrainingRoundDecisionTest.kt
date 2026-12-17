package tech.medo.trainingorchestration.completetraininground

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tech.medo.trainingorchestration.completetraininground.CompleteTrainingRoundCommand
import tech.medo.trainingorchestration.events.TrainingRoundParticipantsSelectedEvent
import tech.medo.trainingorchestration.events.GlobalModelEvaluationSubmittedEvent
import tech.medo.trainingorchestration.events.TrainingRoundCompletedEvent
import tech.medo.trainingorchestration.traininground.TrainingRoundState
import java.util.UUID
import java.math.BigDecimal
import tech.medo.trainingorchestration.domain.types.TrainingRoundParticipant
import tech.medo.trainingorchestration.domain.types.GlobalEvaluationMetrics

class CompleteTrainingRoundDecisionTest {
    @Test
    fun CompleteRoundAfterGlobalEvaluation() {
        val state = TrainingRoundState()
        state.evolve(
            TrainingRoundParticipantsSelectedEvent(
            trainingJobId = UUID.nameUUIDFromBytes("job-1".toByteArray()),
            previousRoundNumber = null,
            federationId = UUID.nameUUIDFromBytes("federation-1".toByteArray()),
            federationName = null,
            trainingRunConfigurationId = java.util.UUID.randomUUID(),
            configurationName = null,
            featureSchemaId = java.util.UUID.randomUUID(),
            featureDomain = null,
            featureSchemaVersion = null,
            trainingJobObjective = "",
            roundId = UUID.nameUUIDFromBytes("round-1".toByteArray()),
            roundNumber = 0,
            maxRounds = 0,
            minimumAccuracy = java.math.BigDecimal.ZERO,
            aggregationAlgorithm = "",
            personalizationMode = null,
            personalizationScope = null,
            personalizedArtifactPolicy = null,
            personalizationMetric = null,
            minimumPersonalizationLift = null,
            minimumNodesPerRound = 0,
            secureAggregationRequired = false,
            selectedOrganizationIds = emptyList(),
            selectedRuntimeIds = emptyList(),
            selectedParticipants = emptyList(),
            selectedOrganizationCount = 0,
            selectedRuntimeCount = 0
            )
        )
        state.evolve(
            GlobalModelEvaluationSubmittedEvent(
            trainingJobId = UUID.nameUUIDFromBytes("job-1".toByteArray()),
            trainingRunConfigurationId = UUID.nameUUIDFromBytes("config-1".toByteArray()),
            trainingJobObjective = "",
            featureSchemaId = java.util.UUID.randomUUID(),
            roundId = UUID.nameUUIDFromBytes("round-1".toByteArray()),
            roundNumber = 0,
            maxRounds = 0,
            minimumAccuracy = java.math.BigDecimal.ZERO,
            aggregatedModelId = UUID.nameUUIDFromBytes("model-1".toByteArray()),
            modelPlugin = "",
            aggregatedModelArtifactUri = "",
            aggregatedModelRegistryRef = "",
            modelFormat = "",
            modelArtifactDigest = "",
            aggregatedModelSignatureUri = null,
            globalAccuracy = java.math.BigDecimal("0.91"),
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
            )
        )

        val command = CompleteTrainingRoundCommand(
            trainingJobId = UUID.nameUUIDFromBytes("job-1".toByteArray()),
            trainingRunConfigurationId = UUID.nameUUIDFromBytes("config-1".toByteArray()),
            trainingJobObjective = "",
            featureSchemaId = java.util.UUID.randomUUID(),
            roundId = UUID.nameUUIDFromBytes("round-1".toByteArray()),
            roundNumber = 0,
            maxRounds = 0,
            minimumAccuracy = java.math.BigDecimal.ZERO,
            aggregatedModelId = UUID.nameUUIDFromBytes("model-1".toByteArray()),
            modelPlugin = "",
            aggregatedModelArtifactUri = "",
            aggregatedModelRegistryRef = "",
            modelFormat = "",
            modelArtifactDigest = "",
            aggregatedModelSignatureUri = null,
            globalAccuracy = java.math.BigDecimal("0.91")
        )

        val events = (object : CompleteTrainingRoundDecision {}).decide(
            command,
            state = state
        )

        val event = events.filterIsInstance<TrainingRoundCompletedEvent>().single()
        assertEquals(UUID.nameUUIDFromBytes("job-1".toByteArray()), event.trainingJobId)
        assertEquals(UUID.nameUUIDFromBytes("config-1".toByteArray()), event.trainingRunConfigurationId)
        assertEquals(command.trainingJobObjective, event.trainingJobObjective)
        assertEquals(command.featureSchemaId, event.featureSchemaId)
        assertEquals(UUID.nameUUIDFromBytes("round-1".toByteArray()), event.roundId)
        assertEquals(command.roundNumber, event.roundNumber)
        assertEquals(command.maxRounds, event.maxRounds)
        assertEquals(command.minimumAccuracy, event.minimumAccuracy)
        assertEquals(UUID.nameUUIDFromBytes("model-1".toByteArray()), event.aggregatedModelId)
        assertEquals(command.modelPlugin, event.modelPlugin)
        assertEquals(command.aggregatedModelArtifactUri, event.aggregatedModelArtifactUri)
        assertEquals(command.aggregatedModelRegistryRef, event.aggregatedModelRegistryRef)
        assertEquals(command.modelFormat, event.modelFormat)
        assertEquals(command.modelArtifactDigest, event.modelArtifactDigest)
        assertEquals(command.aggregatedModelSignatureUri, event.aggregatedModelSignatureUri)
        assertEquals(java.math.BigDecimal("0.91"), event.globalAccuracy)
    }
}
