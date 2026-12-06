package tech.medo.runtimeagentoperations.acceptexecutionplan

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tech.medo.runtimeagentoperations.acceptexecutionplan.AcceptExecutionPlanCommand
import tech.medo.runtimeagentoperations.events.ExecutionPlanReceivedEvent
import tech.medo.runtimeagentoperations.events.ExecutionPlanAcceptedEvent
import tech.medo.runtimeagentoperations.events.ExecutionPlanRejectedEvent
import tech.medo.runtimeagentoperations.roundexecution.RoundExecutionState
import tech.medo.runtimeagentoperations.acceptexecutionplan.AcceptExecutionPlanResult
import java.util.UUID
import java.math.BigDecimal
import java.time.LocalDateTime

class AcceptExecutionPlanDecisionTest {
    @Test
    fun ExecutionPlanAccepted() {
        val state = RoundExecutionState()
        state.evolve(
            ExecutionPlanReceivedEvent(
            executionPlanId = UUID.nameUUIDFromBytes("execution-plan-1".toByteArray()),
            roundExecutionId = java.util.UUID.randomUUID(),
            executionSessionId = java.util.UUID.randomUUID(),
            trainingJobId = java.util.UUID.randomUUID(),
            trainingRunConfigurationId = java.util.UUID.randomUUID(),
            featureSchemaId = java.util.UUID.randomUUID(),
            roundId = java.util.UUID.randomUUID(),
            roundNumber = 0,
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
        )

        val command = AcceptExecutionPlanCommand(
            executionPlanId = UUID.nameUUIDFromBytes("execution-plan-1".toByteArray()),
            roundExecutionId = java.util.UUID.randomUUID(),
            executionSessionId = java.util.UUID.randomUUID(),
            trainingJobId = java.util.UUID.randomUUID(),
            trainingRunConfigurationId = java.util.UUID.randomUUID(),
            featureSchemaId = java.util.UUID.randomUUID(),
            roundId = java.util.UUID.randomUUID(),
            roundNumber = 0,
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

        val events = (object : AcceptExecutionPlanDecision {}).decide(
            command,
            state = state,
            portResult = AcceptExecutionPlanResult.Succeeded(
                localExecutionRequirementsSatisfied = false,
                runtimeIdentityMatched = false,
                runtimeDatasetBindingAvailable = false,
                datasetAccessValidated = false,
                baseModelAvailable = false,
                trainingConfigurationSupported = false,
                runtimeResourceAvailable = false,
                runtimeAgentIdle = false
            ),
            now = LocalDateTime.parse("2026-01-01T00:00:00")
        )

        val event = events.filterIsInstance<ExecutionPlanAcceptedEvent>().single()
        assertEquals(UUID.nameUUIDFromBytes("execution-plan-1".toByteArray()), event.executionPlanId)
        assertEquals(command.roundExecutionId, event.roundExecutionId)
        assertEquals(command.executionSessionId, event.executionSessionId)
        assertEquals(command.trainingJobId, event.trainingJobId)
        assertEquals(command.trainingRunConfigurationId, event.trainingRunConfigurationId)
        assertEquals(command.featureSchemaId, event.featureSchemaId)
        assertEquals(command.roundId, event.roundId)
        assertEquals(command.roundNumber, event.roundNumber)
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
    fun ExecutionPlanRejected() {
        val state = RoundExecutionState()
        state.evolve(
            ExecutionPlanReceivedEvent(
            executionPlanId = UUID.nameUUIDFromBytes("execution-plan-2".toByteArray()),
            roundExecutionId = java.util.UUID.randomUUID(),
            executionSessionId = java.util.UUID.randomUUID(),
            trainingJobId = java.util.UUID.randomUUID(),
            trainingRunConfigurationId = java.util.UUID.randomUUID(),
            featureSchemaId = java.util.UUID.randomUUID(),
            roundId = java.util.UUID.randomUUID(),
            roundNumber = 0,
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
        )

        val command = AcceptExecutionPlanCommand(
            executionPlanId = UUID.nameUUIDFromBytes("execution-plan-2".toByteArray()),
            roundExecutionId = java.util.UUID.randomUUID(),
            executionSessionId = java.util.UUID.randomUUID(),
            trainingJobId = java.util.UUID.randomUUID(),
            trainingRunConfigurationId = java.util.UUID.randomUUID(),
            featureSchemaId = java.util.UUID.randomUUID(),
            roundId = java.util.UUID.randomUUID(),
            roundNumber = 0,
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

        val events = (object : AcceptExecutionPlanDecision {}).decide(
            command,
            state = state,
            portResult = AcceptExecutionPlanResult.Rejected(
                localExecutionRequirementsSatisfied = false,
                runtimeIdentityMatched = false,
                runtimeDatasetBindingAvailable = false,
                datasetAccessValidated = false,
                baseModelAvailable = false,
                trainingConfigurationSupported = false,
                runtimeResourceAvailable = false,
                runtimeAgentIdle = false,
                rejectionReasons = emptyList()
            ),
            now = LocalDateTime.parse("2026-01-01T00:00:00")
        )

        val event = events.filterIsInstance<ExecutionPlanRejectedEvent>().single()
        assertEquals(UUID.nameUUIDFromBytes("execution-plan-2".toByteArray()), event.executionPlanId)
        assertEquals(command.roundExecutionId, event.roundExecutionId)
        assertEquals(command.executionSessionId, event.executionSessionId)
        assertEquals(command.trainingJobId, event.trainingJobId)
        assertEquals(command.trainingRunConfigurationId, event.trainingRunConfigurationId)
        assertEquals(command.featureSchemaId, event.featureSchemaId)
        assertEquals(command.roundId, event.roundId)
        assertEquals(command.roundNumber, event.roundNumber)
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
