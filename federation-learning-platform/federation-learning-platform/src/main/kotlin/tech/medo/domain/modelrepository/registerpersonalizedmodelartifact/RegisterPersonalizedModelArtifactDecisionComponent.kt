package tech.medo.domain.modelrepository.registerpersonalizedmodelartifact

import org.springframework.stereotype.Component
import tech.medo.domain.modelrepository.ArtifactTrainingMetadata
import tech.medo.modelrepository.events.PersonalizedModelArtifactRegisteredEvent
import tech.medo.modelrepository.modelartifact.ModelArtifactState
import tech.medo.modelrepository.registerpersonalizedmodelartifact.RegisterPersonalizedModelArtifactCommand
import tech.medo.modelrepository.registerpersonalizedmodelartifact.RegisterPersonalizedModelArtifactDecision

@Component
class RegisterPersonalizedModelArtifactDecisionComponent(private val metadata: ArtifactTrainingMetadata) : RegisterPersonalizedModelArtifactDecision {
    override fun decide(command: RegisterPersonalizedModelArtifactCommand, state: ModelArtifactState): List<Any> {
        val snapshot = metadata.snapshot(command.trainingJobId, command.roundId, command.roundNumber,
            command.trainingRunConfigurationId, command.featureSchemaId, command.modelPlugin)
        require(snapshot.parent != command.modelId) { "A model cannot be its own parent" }
        val event = super.decide(command, state).single() as PersonalizedModelArtifactRegisteredEvent
        return listOf(event.copy(
            baseGlobalModelId = snapshot.parent,
            featureSchemaVersion = snapshot.schemaVersion, modelInputConfig = snapshot.inputs,
            trainingSnapshot = snapshot.json
        ))
    }
}
