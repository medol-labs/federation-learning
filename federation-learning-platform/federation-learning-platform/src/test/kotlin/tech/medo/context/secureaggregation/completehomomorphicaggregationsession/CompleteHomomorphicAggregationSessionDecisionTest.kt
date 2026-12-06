package tech.medo.secureaggregation.completehomomorphicaggregationsession

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tech.medo.secureaggregation.completehomomorphicaggregationsession.CompleteHomomorphicAggregationSessionCommand
import tech.medo.secureaggregation.events.EncryptedModelUpdateReceivedEvent
import tech.medo.secureaggregation.events.SecureAggregationCompletedEvent
import tech.medo.secureaggregation.events.SecureAggregationFailedEvent
import tech.medo.secureaggregation.secureaggregationsession.SecureAggregationSessionState
import tech.medo.secureaggregation.completehomomorphicaggregationsession.CompleteHomomorphicAggregationSessionResult
import java.util.UUID
import java.math.BigDecimal
import java.time.LocalDateTime

class CompleteHomomorphicAggregationSessionDecisionTest {
    @Test
    fun Publishsealedmodel() {
        val state = SecureAggregationSessionState()
        state.evolve(
            EncryptedModelUpdateReceivedEvent(
            secureAggregationSessionId = java.util.UUID.randomUUID(),
            submissionId = java.util.UUID.randomUUID(),
            trainingJobId = java.util.UUID.randomUUID(),
            trainingRunConfigurationId = java.util.UUID.randomUUID(),
            trainingJobObjective = "",
            featureSchemaId = java.util.UUID.randomUUID(),
            roundId = java.util.UUID.randomUUID(),
            roundNumber = 0,
            maxRounds = 0,
            minimumAccuracy = java.math.BigDecimal.ZERO,
            runtimeId = java.util.UUID.randomUUID(),
            updateArtifactId = java.util.UUID.randomUUID(),
            encryptedUpdateArtifactRef = "",
            encryptedUpdateDigest = "",
            encryptionScheme = "",
            publicKeyVersion = "",
            receivedEncryptedUpdateCount = 0,
            receivedRuntimeIds = emptyList(),
            receivedEncryptedUpdateArtifactRefs = emptyList(),
            selectedParticipantCount = 0
            )
        )

        val command = CompleteHomomorphicAggregationSessionCommand(
            secureAggregationSessionId = java.util.UUID.randomUUID(),
            trainingJobId = java.util.UUID.randomUUID(),
            trainingRunConfigurationId = java.util.UUID.randomUUID(),
            trainingJobObjective = "",
            featureSchemaId = java.util.UUID.randomUUID(),
            roundId = java.util.UUID.randomUUID(),
            roundNumber = 0,
            maxRounds = 0,
            minimumAccuracy = java.math.BigDecimal.ZERO,
            modelPlugin = "",
            aggregatedModelId = java.util.UUID.randomUUID(),
            encryptedUpdateArtifactRefs = emptyList()
        )

        val events = (object : CompleteHomomorphicAggregationSessionDecision {}).decide(
            command,
            state = state,
            portResult = CompleteHomomorphicAggregationSessionResult.Succeeded(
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
            ),
            now = LocalDateTime.parse("2026-01-01T00:00:00")
        )

        val event = events.filterIsInstance<SecureAggregationCompletedEvent>().single()
        assertEquals(command.secureAggregationSessionId, event.secureAggregationSessionId)
        assertEquals(command.trainingJobId, event.trainingJobId)
        assertEquals(command.trainingRunConfigurationId, event.trainingRunConfigurationId)
        assertEquals(command.trainingJobObjective, event.trainingJobObjective)
        assertEquals(command.featureSchemaId, event.featureSchemaId)
        assertEquals(command.roundId, event.roundId)
        assertEquals(command.roundNumber, event.roundNumber)
        assertEquals(command.maxRounds, event.maxRounds)
        assertEquals(command.minimumAccuracy, event.minimumAccuracy)
        assertEquals(command.modelPlugin, event.modelPlugin)
        assertEquals(command.aggregatedModelId, event.aggregatedModelId)
    }

    @Test
    fun Retireunrecoverablelegacysession() {
        val state = SecureAggregationSessionState()
        state.evolve(
            EncryptedModelUpdateReceivedEvent(
            secureAggregationSessionId = java.util.UUID.randomUUID(),
            submissionId = java.util.UUID.randomUUID(),
            trainingJobId = java.util.UUID.randomUUID(),
            trainingRunConfigurationId = java.util.UUID.randomUUID(),
            trainingJobObjective = "",
            featureSchemaId = java.util.UUID.randomUUID(),
            roundId = java.util.UUID.randomUUID(),
            roundNumber = 0,
            maxRounds = 0,
            minimumAccuracy = java.math.BigDecimal.ZERO,
            runtimeId = java.util.UUID.randomUUID(),
            updateArtifactId = java.util.UUID.randomUUID(),
            encryptedUpdateArtifactRef = "",
            encryptedUpdateDigest = "",
            encryptionScheme = "",
            publicKeyVersion = "",
            receivedEncryptedUpdateCount = 0,
            receivedRuntimeIds = emptyList(),
            receivedEncryptedUpdateArtifactRefs = emptyList(),
            selectedParticipantCount = 0
            )
        )

        val command = CompleteHomomorphicAggregationSessionCommand(
            secureAggregationSessionId = java.util.UUID.randomUUID(),
            trainingJobId = java.util.UUID.randomUUID(),
            trainingRunConfigurationId = java.util.UUID.randomUUID(),
            trainingJobObjective = "",
            featureSchemaId = java.util.UUID.randomUUID(),
            roundId = java.util.UUID.randomUUID(),
            roundNumber = 0,
            maxRounds = 0,
            minimumAccuracy = java.math.BigDecimal.ZERO,
            modelPlugin = "",
            aggregatedModelId = java.util.UUID.randomUUID(),
            encryptedUpdateArtifactRefs = emptyList()
        )

        val events = (object : CompleteHomomorphicAggregationSessionDecision {}).decide(
            command,
            state = state,
            portResult = CompleteHomomorphicAggregationSessionResult.Rejected(
                failureReason = ""
            ),
            now = LocalDateTime.parse("2026-01-01T00:00:00")
        )

        val event = events.filterIsInstance<SecureAggregationFailedEvent>().single()
        assertEquals(command.secureAggregationSessionId, event.secureAggregationSessionId)
    }
}
