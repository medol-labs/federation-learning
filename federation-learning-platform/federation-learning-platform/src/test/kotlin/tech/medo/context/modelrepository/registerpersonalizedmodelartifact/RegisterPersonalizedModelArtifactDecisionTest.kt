package tech.medo.modelrepository.registerpersonalizedmodelartifact

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tech.medo.modelrepository.registerpersonalizedmodelartifact.RegisterPersonalizedModelArtifactCommand
import tech.medo.modelrepository.events.PersonalizedModelArtifactRegisteredEvent
import tech.medo.modelrepository.modelartifact.ModelArtifactState
import java.util.UUID

class RegisterPersonalizedModelArtifactDecisionTest {
    @Test
    fun RegisterPersonalizedModelArtifact() {
        val state = ModelArtifactState()


        val command = RegisterPersonalizedModelArtifactCommand(
            modelId = UUID.nameUUIDFromBytes("personalized-model-1".toByteArray()),
            modelName = "",
            modelPlugin = "",
            modelVersion = "",
            modelDescription = null,
            sourceType = "",
            modelScope = "",
            modelArtifactUri = "",
            modelRegistryRef = "",
            modelFormat = "",
            modelArtifactDigest = "",
            modelSignatureUri = null,
            modelSizeBytes = null,
            personalizedModelStorageLocation = null,
            platformManagedArtifactRef = null,
            trainingJobId = java.util.UUID.randomUUID(),
            trainingJobObjective = "",
            roundId = java.util.UUID.randomUUID(),
            trainingRunConfigurationId = java.util.UUID.randomUUID(),
            featureSchemaId = java.util.UUID.randomUUID(),
            roundNumber = 0,
            personalizationMode = null,
            personalizationTargetType = null,
            personalizationTargetId = null,
            personalizationCohortId = null,
            baseGlobalModelId = null
        )

        val events = (object : RegisterPersonalizedModelArtifactDecision {}).decide(
            command,
            state = state
        )

        val event = events.filterIsInstance<PersonalizedModelArtifactRegisteredEvent>().single()
        assertEquals(UUID.nameUUIDFromBytes("personalized-model-1".toByteArray()), event.modelId)
        assertEquals(command.modelName, event.modelName)
        assertEquals(command.modelPlugin, event.modelPlugin)
        assertEquals(command.modelVersion, event.modelVersion)
        assertEquals(command.modelDescription, event.modelDescription)
        assertEquals(command.sourceType, event.sourceType)
        assertEquals(command.modelScope, event.modelScope)
        assertEquals(command.modelArtifactUri, event.modelArtifactUri)
        assertEquals(command.modelRegistryRef, event.modelRegistryRef)
        assertEquals(command.modelFormat, event.modelFormat)
        assertEquals(command.modelArtifactDigest, event.modelArtifactDigest)
        assertEquals(command.modelSignatureUri, event.modelSignatureUri)
        assertEquals(command.modelSizeBytes, event.modelSizeBytes)
        assertEquals(command.personalizedModelStorageLocation, event.personalizedModelStorageLocation)
        assertEquals(command.platformManagedArtifactRef, event.platformManagedArtifactRef)
        assertEquals(command.trainingJobId, event.trainingJobId)
        assertEquals(command.trainingJobObjective, event.trainingJobObjective)
        assertEquals(command.roundId, event.roundId)
        assertEquals(command.personalizationMode, event.personalizationMode)
        assertEquals(command.personalizationTargetType, event.personalizationTargetType)
        assertEquals(command.personalizationTargetId, event.personalizationTargetId)
        assertEquals(command.personalizationCohortId, event.personalizationCohortId)
        assertEquals(command.baseGlobalModelId, event.baseGlobalModelId)
        assertEquals(command.trainingRunConfigurationId, event.trainingRunConfigurationId)
        assertEquals(command.featureSchemaId, event.featureSchemaId)
        assertEquals(command.roundNumber, event.roundNumber)
    }
}
