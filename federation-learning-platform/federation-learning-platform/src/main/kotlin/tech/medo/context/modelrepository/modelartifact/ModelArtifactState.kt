package tech.medo.modelrepository.modelartifact

import org.axonframework.eventsourcing.annotation.EventCriteriaBuilder
import org.axonframework.eventsourcing.annotation.EventSourcingHandler
import org.axonframework.eventsourcing.annotation.reflection.EntityCreator
import org.axonframework.extension.spring.stereotype.EventSourced
import org.axonframework.messaging.eventstreaming.EventCriteria
import org.axonframework.messaging.eventstreaming.Tag
import tech.medo.modelrepository.events.ModelArtifactRegisteredEvent
import tech.medo.modelrepository.events.ModelArtifactDownloadAuthorizedEvent
import tech.medo.modelrepository.events.FederatedModelArtifactRegisteredEvent
import tech.medo.modelrepository.events.PersonalizedModelArtifactRegisteredEvent
import tech.medo.modelrepository.domain.states.ModelArtifactStateEnum

import java.util.UUID;


@EventSourced(idType = ModelArtifactSelection::class)
class ModelArtifactState @EntityCreator constructor() {
    companion object {
        @JvmStatic
        @EventCriteriaBuilder
        fun resolveCriteria(selection: ModelArtifactSelection): EventCriteria = EventCriteria.either(
                EventCriteria.havingTags(Tag.of(ModelArtifactTags.MODEL_NAME, selection.modelName.toString())),
                EventCriteria.havingTags(Tag.of(ModelArtifactTags.MODEL_VERSION, selection.modelVersion.toString()))
        )
    }


    var currentState: ModelArtifactStateEnum? = null
    var modelId: UUID? = null
    var modelName: String? = null
    var modelPlugin: String? = null
    var modelVersion: String? = null
    var modelDescription: String? = null
    var sourceType: String? = null
    var modelArtifactUri: String? = null
    var modelRegistryRef: String? = null
    var modelFormat: String? = null
    var modelArtifactDigest: String? = null
    var modelSignatureUri: String? = null
    var modelSizeBytes: Int? = null
    var downloadUri: String? = null
    var modelScope: String? = null
    var trainingJobId: UUID? = null
    var trainingJobObjective: String? = null
    var roundId: UUID? = null
    var baseGlobalModelId: UUID? = null
    var trainingRunConfigurationId: UUID? = null
    var featureSchemaId: UUID? = null
    var featureSchemaVersion: String? = null
    var roundNumber: Int? = null
    var modelInputConfig: String? = null
    var trainingSnapshot: String? = null
    var personalizedModelStorageLocation: String? = null
    var platformManagedArtifactRef: String? = null
    var personalizationMode: String? = null
    var personalizationTargetType: String? = null
    var personalizationTargetId: UUID? = null
    var personalizationCohortId: UUID? = null

    @EventSourcingHandler
    fun evolve(event: ModelArtifactRegisteredEvent): ModelArtifactState = apply {
        currentState = ModelArtifactStateEnum.Registered
        modelId = event.modelId
        modelName = event.modelName
        modelPlugin = event.modelPlugin
        modelVersion = event.modelVersion
        modelDescription = event.modelDescription
        sourceType = event.sourceType
        modelArtifactUri = event.modelArtifactUri
        modelRegistryRef = event.modelRegistryRef
        modelFormat = event.modelFormat
        modelArtifactDigest = event.modelArtifactDigest
        modelSignatureUri = event.modelSignatureUri
        modelSizeBytes = event.modelSizeBytes
    }

    @EventSourcingHandler
    fun evolve(event: ModelArtifactDownloadAuthorizedEvent): ModelArtifactState = apply {
        modelId = event.modelId
        modelName = event.modelName
        modelVersion = event.modelVersion
        modelFormat = event.modelFormat
        modelArtifactDigest = event.modelArtifactDigest
        downloadUri = event.downloadUri
    }

    @EventSourcingHandler
    fun evolve(event: FederatedModelArtifactRegisteredEvent): ModelArtifactState = apply {
        currentState = ModelArtifactStateEnum.Registered
        modelId = event.modelId
        modelName = event.modelName
        modelPlugin = event.modelPlugin
        modelVersion = event.modelVersion
        modelDescription = event.modelDescription
        sourceType = event.sourceType
        modelScope = event.modelScope
        modelArtifactUri = event.modelArtifactUri
        modelRegistryRef = event.modelRegistryRef
        modelFormat = event.modelFormat
        modelArtifactDigest = event.modelArtifactDigest
        modelSignatureUri = event.modelSignatureUri
        modelSizeBytes = event.modelSizeBytes
        trainingJobId = event.trainingJobId
        trainingJobObjective = event.trainingJobObjective
        roundId = event.roundId
        baseGlobalModelId = event.baseGlobalModelId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        featureSchemaId = event.featureSchemaId
        featureSchemaVersion = event.featureSchemaVersion
        roundNumber = event.roundNumber
        modelInputConfig = event.modelInputConfig
        trainingSnapshot = event.trainingSnapshot
    }

    @EventSourcingHandler
    fun evolve(event: PersonalizedModelArtifactRegisteredEvent): ModelArtifactState = apply {
        currentState = ModelArtifactStateEnum.Registered
        modelId = event.modelId
        modelName = event.modelName
        modelPlugin = event.modelPlugin
        modelVersion = event.modelVersion
        modelDescription = event.modelDescription
        sourceType = event.sourceType
        modelScope = event.modelScope
        modelArtifactUri = event.modelArtifactUri
        modelRegistryRef = event.modelRegistryRef
        modelFormat = event.modelFormat
        modelArtifactDigest = event.modelArtifactDigest
        modelSignatureUri = event.modelSignatureUri
        modelSizeBytes = event.modelSizeBytes
        personalizedModelStorageLocation = event.personalizedModelStorageLocation
        platformManagedArtifactRef = event.platformManagedArtifactRef
        trainingJobId = event.trainingJobId
        trainingJobObjective = event.trainingJobObjective
        roundId = event.roundId
        personalizationMode = event.personalizationMode
        personalizationTargetType = event.personalizationTargetType
        personalizationTargetId = event.personalizationTargetId
        personalizationCohortId = event.personalizationCohortId
        baseGlobalModelId = event.baseGlobalModelId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        featureSchemaId = event.featureSchemaId
        featureSchemaVersion = event.featureSchemaVersion
        roundNumber = event.roundNumber
        modelInputConfig = event.modelInputConfig
        trainingSnapshot = event.trainingSnapshot
    }
}
