package tech.medo.trainingorchestration.generateparticipantexecutionplan

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tech.medo.trainingorchestration.generateparticipantexecutionplan.GenerateParticipantExecutionPlanCommand
import tech.medo.trainingorchestration.events.TrainingRoundStartedEvent
import tech.medo.trainingorchestration.events.ParticipantExecutionPlanGeneratedEvent
import tech.medo.trainingorchestration.events.TrainingRoundCompletedEvent
import java.util.UUID
import java.math.BigDecimal
import tech.medo.trainingorchestration.domain.types.TrainingRoundParticipant

class GenerateParticipantExecutionPlanDecisionTest {
    @Test
    fun GenerateInitialRoundPlanWithInitialModelSnapshot() {


        val command = GenerateParticipantExecutionPlanCommand(
            executionPlanId = java.util.UUID.randomUUID(),
            executionSessionId = java.util.UUID.randomUUID(),
            trainingJobId = UUID.nameUUIDFromBytes("job-1".toByteArray()),
            federationId = java.util.UUID.randomUUID(),
            federationName = null,
            trainingRunConfigurationId = java.util.UUID.randomUUID(),
            configurationName = null,
            trainingJobObjective = "",
            featureSchemaId = java.util.UUID.randomUUID(),
            roundId = UUID.nameUUIDFromBytes("round-1".toByteArray()),
            roundNumber = 1,
            runtimeId = java.util.UUID.randomUUID(),
            datasetId = null,
            organizationId = java.util.UUID.randomUUID(),
            personalizationMode = null,
            personalizationScope = null,
            personalizedArtifactPolicy = null,
            personalizationMetric = null,
            minimumPersonalizationLift = null,
            personalizationTargetType = null,
            personalizationTargetId = null,
            personalizationCohortId = null,
            personalizationProfileId = null,
            baseModelId = java.util.UUID.randomUUID(),
            baseModelArtifactUri = "",
            baseModelRegistryRef = "",
            modelInputConfig = null,
            baseModelPlugin = "",
            baseModelFormat = "",
            baseModelArtifactDigest = "",
            baseModelSignatureUri = null,
            personalizedBaseModelId = null,
            personalizedBaseModelArtifactUri = null,
            personalizedBaseModelArtifactDigest = null,
            runtimeEngineProfileId = java.util.UUID.randomUUID(),
            runtimeEngineProfileName = null,
            runtimeEnginePluginProfile = "",
            runtimeEngineImage = "",
            runtimeEngineImageDigest = null,
            secureAggregationRequired = false,
            secureAggregationSessionId = null,
            encryptionScheme = null,
            publicKeyVersion = null,
            publicKeyRef = null,
            encryptedParameterScale = null
        )

        val events = (object : GenerateParticipantExecutionPlanDecision {}).decide(
            command
        )

        val event = events.filterIsInstance<ParticipantExecutionPlanGeneratedEvent>().single()
        assertEquals(command.executionPlanId, event.executionPlanId)
        assertEquals(command.executionSessionId, event.executionSessionId)
        assertEquals(UUID.nameUUIDFromBytes("job-1".toByteArray()), event.trainingJobId)
        assertEquals(command.federationId, event.federationId)
        assertEquals(command.federationName, event.federationName)
        assertEquals(command.trainingRunConfigurationId, event.trainingRunConfigurationId)
        assertEquals(command.configurationName, event.configurationName)
        assertEquals(command.trainingJobObjective, event.trainingJobObjective)
        assertEquals(command.featureSchemaId, event.featureSchemaId)
        assertEquals(UUID.nameUUIDFromBytes("round-1".toByteArray()), event.roundId)
        assertEquals(1, event.roundNumber)
        assertEquals(command.runtimeId, event.runtimeId)
        assertEquals(command.datasetId, event.datasetId)
        assertEquals(command.organizationId, event.organizationId)
        assertEquals(command.personalizationMode, event.personalizationMode)
        assertEquals(command.personalizationScope, event.personalizationScope)
        assertEquals(command.personalizedArtifactPolicy, event.personalizedArtifactPolicy)
        assertEquals(command.personalizationMetric, event.personalizationMetric)
        assertEquals(command.minimumPersonalizationLift, event.minimumPersonalizationLift)
        assertEquals(command.personalizationTargetType, event.personalizationTargetType)
        assertEquals(command.personalizationTargetId, event.personalizationTargetId)
        assertEquals(command.personalizationCohortId, event.personalizationCohortId)
        assertEquals(command.personalizationProfileId, event.personalizationProfileId)
        assertEquals(command.baseModelId, event.baseModelId)
        assertEquals(command.baseModelArtifactUri, event.baseModelArtifactUri)
        assertEquals(command.baseModelRegistryRef, event.baseModelRegistryRef)
        assertEquals(command.modelInputConfig, event.modelInputConfig)
        assertEquals(command.baseModelPlugin, event.baseModelPlugin)
        assertEquals(command.baseModelFormat, event.baseModelFormat)
        assertEquals(command.baseModelArtifactDigest, event.baseModelArtifactDigest)
        assertEquals(command.baseModelSignatureUri, event.baseModelSignatureUri)
        assertEquals(command.personalizedBaseModelId, event.personalizedBaseModelId)
        assertEquals(command.personalizedBaseModelArtifactUri, event.personalizedBaseModelArtifactUri)
        assertEquals(command.personalizedBaseModelArtifactDigest, event.personalizedBaseModelArtifactDigest)
        assertEquals(command.runtimeEngineProfileId, event.runtimeEngineProfileId)
        assertEquals(command.runtimeEngineProfileName, event.runtimeEngineProfileName)
        assertEquals(command.runtimeEnginePluginProfile, event.runtimeEnginePluginProfile)
        assertEquals(command.runtimeEngineImage, event.runtimeEngineImage)
        assertEquals(command.runtimeEngineImageDigest, event.runtimeEngineImageDigest)
        assertEquals(command.secureAggregationRequired, event.secureAggregationRequired)
        assertEquals(command.secureAggregationSessionId, event.secureAggregationSessionId)
        assertEquals(command.encryptionScheme, event.encryptionScheme)
        assertEquals(command.publicKeyVersion, event.publicKeyVersion)
        assertEquals(command.publicKeyRef, event.publicKeyRef)
        assertEquals(command.encryptedParameterScale, event.encryptedParameterScale)
    }

    @Test
    fun GenerateLaterRoundPlanWithAggregatedModelSnapshot() {


        val command = GenerateParticipantExecutionPlanCommand(
            executionPlanId = java.util.UUID.randomUUID(),
            executionSessionId = java.util.UUID.randomUUID(),
            trainingJobId = UUID.nameUUIDFromBytes("job-1".toByteArray()),
            federationId = java.util.UUID.randomUUID(),
            federationName = null,
            trainingRunConfigurationId = java.util.UUID.randomUUID(),
            configurationName = null,
            trainingJobObjective = "",
            featureSchemaId = java.util.UUID.randomUUID(),
            roundId = UUID.nameUUIDFromBytes("round-2".toByteArray()),
            roundNumber = 2,
            runtimeId = java.util.UUID.randomUUID(),
            datasetId = null,
            organizationId = java.util.UUID.randomUUID(),
            personalizationMode = null,
            personalizationScope = null,
            personalizedArtifactPolicy = null,
            personalizationMetric = null,
            minimumPersonalizationLift = null,
            personalizationTargetType = null,
            personalizationTargetId = null,
            personalizationCohortId = null,
            personalizationProfileId = null,
            baseModelId = java.util.UUID.randomUUID(),
            baseModelArtifactUri = "",
            baseModelRegistryRef = "",
            modelInputConfig = null,
            baseModelPlugin = "",
            baseModelFormat = "",
            baseModelArtifactDigest = "",
            baseModelSignatureUri = null,
            personalizedBaseModelId = null,
            personalizedBaseModelArtifactUri = null,
            personalizedBaseModelArtifactDigest = null,
            runtimeEngineProfileId = java.util.UUID.randomUUID(),
            runtimeEngineProfileName = null,
            runtimeEnginePluginProfile = "",
            runtimeEngineImage = "",
            runtimeEngineImageDigest = null,
            secureAggregationRequired = false,
            secureAggregationSessionId = null,
            encryptionScheme = null,
            publicKeyVersion = null,
            publicKeyRef = null,
            encryptedParameterScale = null
        )

        val events = (object : GenerateParticipantExecutionPlanDecision {}).decide(
            command
        )

        val event = events.filterIsInstance<ParticipantExecutionPlanGeneratedEvent>().single()
        assertEquals(command.executionPlanId, event.executionPlanId)
        assertEquals(command.executionSessionId, event.executionSessionId)
        assertEquals(UUID.nameUUIDFromBytes("job-1".toByteArray()), event.trainingJobId)
        assertEquals(command.federationId, event.federationId)
        assertEquals(command.federationName, event.federationName)
        assertEquals(command.trainingRunConfigurationId, event.trainingRunConfigurationId)
        assertEquals(command.configurationName, event.configurationName)
        assertEquals(command.trainingJobObjective, event.trainingJobObjective)
        assertEquals(command.featureSchemaId, event.featureSchemaId)
        assertEquals(UUID.nameUUIDFromBytes("round-2".toByteArray()), event.roundId)
        assertEquals(2, event.roundNumber)
        assertEquals(command.runtimeId, event.runtimeId)
        assertEquals(command.datasetId, event.datasetId)
        assertEquals(command.organizationId, event.organizationId)
        assertEquals(command.personalizationMode, event.personalizationMode)
        assertEquals(command.personalizationScope, event.personalizationScope)
        assertEquals(command.personalizedArtifactPolicy, event.personalizedArtifactPolicy)
        assertEquals(command.personalizationMetric, event.personalizationMetric)
        assertEquals(command.minimumPersonalizationLift, event.minimumPersonalizationLift)
        assertEquals(command.personalizationTargetType, event.personalizationTargetType)
        assertEquals(command.personalizationTargetId, event.personalizationTargetId)
        assertEquals(command.personalizationCohortId, event.personalizationCohortId)
        assertEquals(command.personalizationProfileId, event.personalizationProfileId)
        assertEquals(command.baseModelId, event.baseModelId)
        assertEquals(command.baseModelArtifactUri, event.baseModelArtifactUri)
        assertEquals(command.baseModelRegistryRef, event.baseModelRegistryRef)
        assertEquals(command.modelInputConfig, event.modelInputConfig)
        assertEquals(command.baseModelPlugin, event.baseModelPlugin)
        assertEquals(command.baseModelFormat, event.baseModelFormat)
        assertEquals(command.baseModelArtifactDigest, event.baseModelArtifactDigest)
        assertEquals(command.baseModelSignatureUri, event.baseModelSignatureUri)
        assertEquals(command.personalizedBaseModelId, event.personalizedBaseModelId)
        assertEquals(command.personalizedBaseModelArtifactUri, event.personalizedBaseModelArtifactUri)
        assertEquals(command.personalizedBaseModelArtifactDigest, event.personalizedBaseModelArtifactDigest)
        assertEquals(command.runtimeEngineProfileId, event.runtimeEngineProfileId)
        assertEquals(command.runtimeEngineProfileName, event.runtimeEngineProfileName)
        assertEquals(command.runtimeEnginePluginProfile, event.runtimeEnginePluginProfile)
        assertEquals(command.runtimeEngineImage, event.runtimeEngineImage)
        assertEquals(command.runtimeEngineImageDigest, event.runtimeEngineImageDigest)
        assertEquals(command.secureAggregationRequired, event.secureAggregationRequired)
        assertEquals(command.secureAggregationSessionId, event.secureAggregationSessionId)
        assertEquals(command.encryptionScheme, event.encryptionScheme)
        assertEquals(command.publicKeyVersion, event.publicKeyVersion)
        assertEquals(command.publicKeyRef, event.publicKeyRef)
        assertEquals(command.encryptedParameterScale, event.encryptedParameterScale)
    }
}
