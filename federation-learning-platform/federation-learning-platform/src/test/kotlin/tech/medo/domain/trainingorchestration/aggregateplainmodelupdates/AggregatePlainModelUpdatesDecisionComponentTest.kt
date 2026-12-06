package tech.medo.domain.trainingorchestration.aggregateplainmodelupdates

import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import tech.medo.trainingorchestration.aggregateplainmodelupdates.AggregatePlainModelUpdatesCommand
import tech.medo.trainingorchestration.aggregateplainmodelupdates.AggregatePlainModelUpdatesResult
import tech.medo.trainingorchestration.events.PlainModelAggregationCompletedEvent
import tech.medo.trainingorchestration.events.PersonalizedModelResultRecordedEvent
import tech.medo.infrastructure.secondary.trainingorchestration.traininground.aggregateplainmodelupdates.ParticipantAggregate
import tech.medo.infrastructure.secondary.trainingorchestration.traininground.aggregateplainmodelupdates.ParticipantAggregateStore
import tech.medo.trainingorchestration.traininground.TrainingRoundState
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelProjection
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelRepository

class AggregatePlainModelUpdatesDecisionComponentTest {
    private val configurationId = UUID.randomUUID()
    private val repository = mock(TrainingRunConfigurationCatalogReadModelRepository::class.java)
    private val artifacts = mock(ParticipantAggregateStore::class.java)
    private val decision = AggregatePlainModelUpdatesDecisionComponent(repository, artifacts)
    private val command = AggregatePlainModelUpdatesCommand(
        trainingJobId = UUID.randomUUID(), trainingRunConfigurationId = configurationId,
        trainingJobObjective = "Multi-round training", featureSchemaId = UUID.randomUUID(),
        roundId = UUID.randomUUID(), roundNumber = 1, maxRounds = 2, minimumAccuracy = BigDecimal.ONE,
        modelPlugin = "", aggregationAlgorithm = "FED_AVG_JSON", modelUpdateArtifactRefs = emptyList(),
    )
    private val result = AggregatePlainModelUpdatesResult.Succeeded(
        "global", "round-1", null, "FEDERATED_TRAINING", "https://example.test/model.json",
        "test", "JSON", "sha256:" + "0".repeat(64), null, 100,
    )

    @Test
    fun `aggregated artifact retains configured plugin for the next round`() {
        configuration("SKLEARN_LOGISTIC_REGRESSION")
        val event = decision.decide(command, TrainingRoundState(), result, LocalDateTime.now()).single()
            as PlainModelAggregationCompletedEvent
        assertEquals("SKLEARN_LOGISTIC_REGRESSION", event.modelPlugin)
        assertEquals(command.aggregatedModelId, event.aggregatedModelId)
    }

    @Test
    fun `participant aggregation records each uploaded model with its owner`() {
        configuration("PYTORCH_LSTM")
        val owners = List(2) { UUID.randomUUID() }
        val state = TrainingRoundState().apply { acceptedRuntimeIds = owners }
        val fedamp = command.copy(aggregationAlgorithm = "FEDAMP", modelUpdateArtifactRefs = listOf("first", "second"))
        val uploaded = owners.map { ParticipantAggregate(UUID.randomUUID(), "https://support/$it", "sha256:$it") }
        assertThrows(IllegalStateException::class.java) { decision.decide(fedamp, state, result, LocalDateTime.now()) }
        owners.zip(uploaded).forEach { (owner, artifact) ->
            `when`(artifacts.find(command.aggregatedModelId, owner)).thenReturn(artifact)
        }
        val events = decision.decide(fedamp, state, result, LocalDateTime.now())
        assertEquals(3, events.size)
        assertEquals(owners, events.filterIsInstance<PersonalizedModelResultRecordedEvent>().map { event ->
            val artifact = uploaded[owners.indexOf(event.runtimeId)]
            assertEquals(artifact.fileId, event.personalizedModelId)
            assertEquals(artifact.uri, event.platformManagedArtifactRef)
            assertEquals(artifact.digest, event.personalizedModelArtifactDigest)
            assertEquals("PARTICIPANT", event.personalizationScope)
            assertEquals("PLATFORM_MANAGED", event.personalizedModelStorageLocation)
            assertEquals(null, event.modelUpdateSubmissionId)
            event.personalizationTargetId
        })
    }

    @Test
    fun `missing or conflicting plugin is not silently accepted`() {
        assertThrows(IllegalArgumentException::class.java) {
            decision.decide(command, TrainingRoundState(), result, LocalDateTime.now())
        }
        configuration("")
        assertThrows(IllegalArgumentException::class.java) {
            decision.decide(command, TrainingRoundState(), result, LocalDateTime.now())
        }
        configuration("SKLEARN_LOGISTIC_REGRESSION")
        assertThrows(IllegalArgumentException::class.java) {
            decision.decide(command.copy(modelPlugin = "OTHER"), TrainingRoundState(), result, LocalDateTime.now())
        }
    }

    private fun configuration(plugin: String) {
        `when`(repository.findProjectionById(configurationId)).thenReturn(
            TrainingRunConfigurationCatalogReadModelProjection().apply { initialModelPlugin = plugin },
        )
    }
}
