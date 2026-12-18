package tech.medo.infrastructure.secondary.modelrepository.modelartifact

import com.fasterxml.jackson.databind.ObjectMapper
import java.math.BigDecimal
import java.util.Optional
import java.util.UUID
import org.axonframework.messaging.core.MessageType
import org.axonframework.messaging.eventhandling.GenericEventMessage
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import tech.medo.domain.modelrepository.ArtifactTrainingMetadata
import tech.medo.domain.modelrepository.registerfederatedmodelartifact.RegisterFederatedModelArtifactDecisionComponent
import tech.medo.modelrepository.events.FederatedModelArtifactRegisteredEvent
import tech.medo.modelrepository.modelartifact.ModelArtifactState
import tech.medo.modelrepository.modelartifactcatalog.*
import tech.medo.modelrepository.registerfederatedmodelartifact.RegisterFederatedModelArtifactCommand
import tech.medo.trainingorchestration.events.GlobalModelEvaluationSubmittedEvent
import tech.medo.trainingorchestration.events.TrainingJobCompletedEvent
import tech.medo.trainingorchestration.trainingroundprogress.*
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.*

class ArtifactMetadataUpdaterTest {
    private val mapper = ObjectMapper().findAndRegisterModules()
    private val job = UUID.randomUUID()
    private val round = UUID.randomUUID()
    private val configId = UUID.randomUUID()
    private val schema = UUID.randomUUID()
    private val model = UUID.randomUUID()
    private val parent = UUID.randomUUID()
    private val accuracy = BigDecimal("0.8")
    private fun message(event: Any) = GenericEventMessage(MessageType(event.javaClass), event)

    private fun registered(): FederatedModelArtifactRegisteredEvent {
        val configs = mock(TrainingRunConfigurationCatalogReadModelRepository::class.java)
        val rounds = mock(TrainingRoundProgressReadModelRepository::class.java)
        val config = TrainingRunConfigurationCatalogReadModelProjection().apply {
            initialModelPlugin = "plugin"
            featureSchemaId = schema
            featureSchemaVersion = "v1"
            localEpochs = 3
            evaluationConfig = """{"mode":"CENTRAL_VALIDATION","validationDataset":{"version":"holdout-v1","sha256":"hash"},
                "testDataset":{"id":"test","version":"v2","sha256":"${"a".repeat(64)}"}}"""
            modelInputConfig = """{"features":["x"]}"""
            userId = "not-for-export"
        }
        `when`(configs.findProjectionById(configId)).thenReturn(config)
        `when`(rounds.findProjectionById(TrainingRoundProgressReadModelKey(job, round))).thenReturn(
            TrainingRoundProgressReadModelProjection().apply {
                trainingRunConfigurationId = configId
                roundNumber = 2
                baseModelId = parent
            }
        )
        val command = RegisterFederatedModelArtifactCommand(model, "model", "plugin", "2", null,
            "FEDERATED_TRAINING", "", "uri", "registry", "JSON", "digest", null, 10, job,
            "objective", round, configId, schema, 2)
        val decision = RegisterFederatedModelArtifactDecisionComponent(ArtifactTrainingMetadata(configs, rounds, mapper))
        val event = decision.decide(command, ModelArtifactState()).single() as FederatedModelArtifactRegisteredEvent
        config.localEpochs = 7
        assertEquals(3, mapper.readTree(event.trainingSnapshot).required("localEpochs").intValue())
        assertFalse(event.trainingSnapshot!!.contains("not-for-export"))
        assertEquals(parent, event.baseGlobalModelId)
        assertEquals("GLOBAL", event.modelScope)
        assertThrows(IllegalStateException::class.java) {
            decision.decide(command.copy(featureSchemaId = UUID.randomUUID()), ModelArtifactState())
        }
        return event
    }

    @Test
    fun registrationEvaluationAndWinnerConvergeInAnyOrder() {
        val registration = registered()
        val evaluation = GlobalModelEvaluationSubmittedEvent(job, configId, "objective", schema, round, 2, 5,
            BigDecimal.ZERO, model, "plugin", "uri", "registry", "JSON", "digest", null, accuracy, null,
            "holdout-v1", "hash", 10, "BINARY_CLASSIFICATION", null, 4, 4, 1, 1)
        val winner = TrainingJobCompletedEvent(job, UUID.randomUUID(), model, "digest", accuracy, round,
            "objective", "PATIENCE_EXHAUSTED")
        for (order in listOf("rew", "rwe", "erw", "ewr", "wer", "wre")) {
            val rows = mock(ModelArtifactCatalogReadModelRepository::class.java)
            val inboxes = mock(ArtifactMetadataInboxes::class.java)
            var row: ModelArtifactCatalogReadModelProjection? = null
            var inbox: ArtifactMetadataInbox? = null
            `when`(rows.findProjectionById(model)).thenAnswer { row }
            doAnswer { row = it.getArgument(0); null }.`when`(rows).save(anyProjection())
            `when`(inboxes.findById(model)).thenAnswer { Optional.ofNullable(inbox) }
            `when`(inboxes.save(any(ArtifactMetadataInbox::class.java))).thenAnswer {
                inbox = it.getArgument(0)
                inbox
            }
            val updater = ArtifactMetadataUpdater(rows, inboxes, mapper)
            for (step in order + order) {
                when (step) {
                    'r' -> updater.update(registration, message(registration))
                    'e' -> updater.update(evaluation, message(evaluation))
                    'w' -> updater.update(winner, message(winner))
                }
            }
            assertEquals(true, row?.selectedForJob, order)
            assertEquals(accuracy, row?.globalAccuracy, order)
            assertEquals("hash", row?.validationDatasetDigest)
            assertEquals(parent, row?.baseGlobalModelId)
            assertEquals("v1", row?.featureSchemaVersion)
            assertNull(inbox?.pendingEvaluation)
            assertNotNull(inbox?.testDueAt)
            inbox!!.testDueAt = null
            inbox!!.testReport = """{"status":"SUCCEEDED","globalAccuracy":0.25}"""
            updater.update(evaluation, message(evaluation))
            assertNull(inbox?.testDueAt)
            assertEquals(accuracy, row?.globalAccuracy)
            assertEquals(0.25, mapper.readTree(row!!.evaluationSummary).at("/independentTest/globalAccuracy").asDouble())
            assertThrows(IllegalArgumentException::class.java) {
                updater.update(winner.copy(finalModelArtifactDigest = "wrong"), message(winner))
            }
        }
    }

    private fun anyProjection(): ModelArtifactCatalogReadModelProjection =
        any(ModelArtifactCatalogReadModelProjection::class.java) ?: ModelArtifactCatalogReadModelProjection()
}
