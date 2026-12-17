package tech.medo.domain.modelrepository.registerfederatedmodelartifact

import org.springframework.stereotype.Component
import tech.medo.domain.modelrepository.ArtifactTrainingMetadata
import tech.medo.modelrepository.events.FederatedModelArtifactRegisteredEvent
import tech.medo.modelrepository.modelartifact.ModelArtifactState
import tech.medo.modelrepository.registerfederatedmodelartifact.RegisterFederatedModelArtifactCommand
import tech.medo.modelrepository.registerfederatedmodelartifact.RegisterFederatedModelArtifactDecision

@Component
class RegisterFederatedModelArtifactDecisionComponent(private val metadata: ArtifactTrainingMetadata) : RegisterFederatedModelArtifactDecision {
    override fun decide(command: RegisterFederatedModelArtifactCommand, state: ModelArtifactState): List<Any> {
        val snapshot = metadata.snapshot(command.trainingJobId, command.roundId, command.roundNumber,
            command.trainingRunConfigurationId, command.featureSchemaId, command.modelPlugin)
        require(snapshot.parent != command.modelId) { "A model cannot be its own parent" }
        val event = super.decide(command, state).single() as FederatedModelArtifactRegisteredEvent
        return listOf(event.copy(
            modelScope = "GLOBAL", baseGlobalModelId = snapshot.parent,
            featureSchemaVersion = snapshot.schemaVersion, modelInputConfig = snapshot.inputs,
            trainingSnapshot = snapshot.json
        ))
    }
}
