package tech.medo.trainingorchestration.definetrainingrunconfiguration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tech.medo.trainingorchestration.definetrainingrunconfiguration.DefineTrainingRunConfigurationCommand
import tech.medo.trainingorchestration.events.TrainingRunConfigurationDefinedEvent
import java.util.UUID
import java.math.BigDecimal

class DefineTrainingRunConfigurationDecisionTest {
    @Test
    fun DefineRunnableConfiguration() {


        val command = DefineTrainingRunConfigurationCommand(
            trainingRunConfigurationId = UUID.nameUUIDFromBytes("cfg-1".toByteArray()),
            configurationName = "Readmission Risk Baseline",
            federationId = UUID.nameUUIDFromBytes("fed-1".toByteArray()),
            federationName = null,
            featureSchemaId = UUID.nameUUIDFromBytes("schema-1".toByteArray()),
            featureDomain = null,
            featureSchemaVersion = null,
            initialModelId = UUID.nameUUIDFromBytes("model-1".toByteArray()),
            initialModelName = null,
            initialModelPlugin = null,
            initialModelVersion = null,
            runtimeEngineProfileId = UUID.nameUUIDFromBytes("engine-profile-1".toByteArray()),
            runtimeEngineProfileName = null,
            runtimeEnginePluginProfile = "",
            runtimeEngineImage = "",
            runtimeEngineImageDigest = null,
            strategyName = "FED_AVG",
            aggregationAlgorithm = "FEDERATED_AVERAGING",
            personalizationMode = "GLOBAL_ONLY",
            personalizationScope = "FEDERATION",
            personalizedArtifactPolicy = "NONE",
            personalizationMetric = null,
            minimumPersonalizationLift = null,
            maxRounds = 10,
            minimumNodesPerRound = 3,
            roundTimeoutSeconds = 1800,
            nodeResponseTimeoutSeconds = 300,
            localEpochs = 2,
            batchSize = 64,
            learningRate = java.math.BigDecimal("0.01"),
            optimizer = "SGD",
            lossFunction = "CROSS_ENTROPY",
            modelInputConfig = null,
            evaluationConfig = null,
            selectionMetric = null,
            targetScore = null,
            patienceRounds = null,
            gradientClippingNorm = null,
            secureAggregationRequired = true,
            minimumAccuracy = java.math.BigDecimal("0.9"),
            minimumFairnessScore = null
        )

        val events = (object : DefineTrainingRunConfigurationDecision {}).decide(
            command
        )

        val event = events.filterIsInstance<TrainingRunConfigurationDefinedEvent>().single()
        assertEquals(UUID.nameUUIDFromBytes("cfg-1".toByteArray()), event.trainingRunConfigurationId)
        assertEquals("Readmission Risk Baseline", event.configurationName)
        assertEquals(UUID.nameUUIDFromBytes("fed-1".toByteArray()), event.federationId)
        assertEquals(command.federationName, event.federationName)
        assertEquals(UUID.nameUUIDFromBytes("schema-1".toByteArray()), event.featureSchemaId)
        assertEquals(command.featureDomain, event.featureDomain)
        assertEquals(command.featureSchemaVersion, event.featureSchemaVersion)
        assertEquals(UUID.nameUUIDFromBytes("model-1".toByteArray()), event.initialModelId)
        assertEquals(command.initialModelName, event.initialModelName)
        assertEquals(command.initialModelPlugin, event.initialModelPlugin)
        assertEquals(command.initialModelVersion, event.initialModelVersion)
        assertEquals(UUID.nameUUIDFromBytes("engine-profile-1".toByteArray()), event.runtimeEngineProfileId)
        assertEquals(command.runtimeEngineProfileName, event.runtimeEngineProfileName)
        assertEquals(command.runtimeEnginePluginProfile, event.runtimeEnginePluginProfile)
        assertEquals(command.runtimeEngineImage, event.runtimeEngineImage)
        assertEquals(command.runtimeEngineImageDigest, event.runtimeEngineImageDigest)
        assertEquals("FED_AVG", event.strategyName)
        assertEquals("FEDERATED_AVERAGING", event.aggregationAlgorithm)
        assertEquals("GLOBAL_ONLY", event.personalizationMode)
        assertEquals("FEDERATION", event.personalizationScope)
        assertEquals("NONE", event.personalizedArtifactPolicy)
        assertEquals(command.personalizationMetric, event.personalizationMetric)
        assertEquals(command.minimumPersonalizationLift, event.minimumPersonalizationLift)
        assertEquals(10, event.maxRounds)
        assertEquals(3, event.minimumNodesPerRound)
        assertEquals(1800, event.roundTimeoutSeconds)
        assertEquals(300, event.nodeResponseTimeoutSeconds)
        assertEquals(2, event.localEpochs)
        assertEquals(64, event.batchSize)
        assertEquals(java.math.BigDecimal("0.01"), event.learningRate)
        assertEquals("SGD", event.optimizer)
        assertEquals("CROSS_ENTROPY", event.lossFunction)
        assertEquals(command.modelInputConfig, event.modelInputConfig)
        assertEquals(command.evaluationConfig, event.evaluationConfig)
        assertEquals(command.selectionMetric, event.selectionMetric)
        assertEquals(command.targetScore, event.targetScore)
        assertEquals(command.patienceRounds, event.patienceRounds)
        assertEquals(command.gradientClippingNorm, event.gradientClippingNorm)
        assertEquals(true, event.secureAggregationRequired)
        assertEquals(java.math.BigDecimal("0.9"), event.minimumAccuracy)
        assertEquals(command.minimumFairnessScore, event.minimumFairnessScore)
    }
}
