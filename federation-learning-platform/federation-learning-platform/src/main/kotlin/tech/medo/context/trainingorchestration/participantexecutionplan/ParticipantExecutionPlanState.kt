package tech.medo.trainingorchestration.participantexecutionplan

import org.axonframework.eventsourcing.annotation.EventCriteriaBuilder
import org.axonframework.eventsourcing.annotation.EventSourcingHandler
import org.axonframework.eventsourcing.annotation.reflection.EntityCreator
import org.axonframework.extension.spring.stereotype.EventSourced
import org.axonframework.messaging.eventstreaming.EventCriteria
import org.axonframework.messaging.eventstreaming.Tag
import tech.medo.trainingorchestration.events.ParticipantExecutionPlanGeneratedEvent
import tech.medo.trainingorchestration.events.ParticipantExecutionPlanDispatchedEvent
import tech.medo.trainingorchestration.domain.states.ParticipantExecutionPlanStateEnum

import java.util.UUID;
import java.math.BigDecimal;


@EventSourced(idType = UUID::class, tagKey = ParticipantExecutionPlanTags.EXECUTION_PLAN_ID)
class ParticipantExecutionPlanState @EntityCreator constructor() {

    var currentState: ParticipantExecutionPlanStateEnum? = null
    var executionPlanId: UUID? = null
    var executionSessionId: UUID? = null
    var trainingJobId: UUID? = null
    var federationId: UUID? = null
    var federationName: String? = null
    var trainingRunConfigurationId: UUID? = null
    var configurationName: String? = null
    var trainingJobObjective: String? = null
    var featureSchemaId: UUID? = null
    var roundId: UUID? = null
    var roundNumber: Int? = null
    var runtimeId: UUID? = null
    var datasetId: UUID? = null
    var organizationId: UUID? = null
    var personalizationMode: String? = null
    var personalizationScope: String? = null
    var personalizedArtifactPolicy: String? = null
    var personalizationMetric: String? = null
    var minimumPersonalizationLift: BigDecimal? = null
    var personalizationTargetType: String? = null
    var personalizationTargetId: UUID? = null
    var personalizationCohortId: UUID? = null
    var personalizationProfileId: UUID? = null
    var baseModelId: UUID? = null
    var baseModelArtifactUri: String? = null
    var baseModelRegistryRef: String? = null
    var modelInputConfig: String? = null
    var baseModelPlugin: String? = null
    var baseModelFormat: String? = null
    var baseModelArtifactDigest: String? = null
    var baseModelSignatureUri: String? = null
    var personalizedBaseModelId: UUID? = null
    var personalizedBaseModelArtifactUri: String? = null
    var personalizedBaseModelArtifactDigest: String? = null
    var runtimeEngineProfileId: UUID? = null
    var runtimeEngineProfileName: String? = null
    var runtimeEnginePluginProfile: String? = null
    var runtimeEngineImage: String? = null
    var runtimeEngineImageDigest: String? = null
    var secureAggregationRequired: Boolean? = null
    var secureAggregationSessionId: UUID? = null
    var encryptionScheme: String? = null
    var publicKeyVersion: String? = null
    var publicKeyRef: String? = null
    var encryptedParameterScale: Int? = null

    @EventSourcingHandler
    fun evolve(event: ParticipantExecutionPlanGeneratedEvent): ParticipantExecutionPlanState = apply {
        currentState = ParticipantExecutionPlanStateEnum.PlanGenerated
        executionPlanId = event.executionPlanId
        executionSessionId = event.executionSessionId
        trainingJobId = event.trainingJobId
        federationId = event.federationId
        federationName = event.federationName
        trainingRunConfigurationId = event.trainingRunConfigurationId
        configurationName = event.configurationName
        trainingJobObjective = event.trainingJobObjective
        featureSchemaId = event.featureSchemaId
        roundId = event.roundId
        roundNumber = event.roundNumber
        runtimeId = event.runtimeId
        datasetId = event.datasetId
        organizationId = event.organizationId
        personalizationMode = event.personalizationMode
        personalizationScope = event.personalizationScope
        personalizedArtifactPolicy = event.personalizedArtifactPolicy
        personalizationMetric = event.personalizationMetric
        minimumPersonalizationLift = event.minimumPersonalizationLift
        personalizationTargetType = event.personalizationTargetType
        personalizationTargetId = event.personalizationTargetId
        personalizationCohortId = event.personalizationCohortId
        personalizationProfileId = event.personalizationProfileId
        baseModelId = event.baseModelId
        baseModelArtifactUri = event.baseModelArtifactUri
        baseModelRegistryRef = event.baseModelRegistryRef
        modelInputConfig = event.modelInputConfig
        baseModelPlugin = event.baseModelPlugin
        baseModelFormat = event.baseModelFormat
        baseModelArtifactDigest = event.baseModelArtifactDigest
        baseModelSignatureUri = event.baseModelSignatureUri
        personalizedBaseModelId = event.personalizedBaseModelId
        personalizedBaseModelArtifactUri = event.personalizedBaseModelArtifactUri
        personalizedBaseModelArtifactDigest = event.personalizedBaseModelArtifactDigest
        runtimeEngineProfileId = event.runtimeEngineProfileId
        runtimeEngineProfileName = event.runtimeEngineProfileName
        runtimeEnginePluginProfile = event.runtimeEnginePluginProfile
        runtimeEngineImage = event.runtimeEngineImage
        runtimeEngineImageDigest = event.runtimeEngineImageDigest
        secureAggregationRequired = event.secureAggregationRequired
        secureAggregationSessionId = event.secureAggregationSessionId
        encryptionScheme = event.encryptionScheme
        publicKeyVersion = event.publicKeyVersion
        publicKeyRef = event.publicKeyRef
        encryptedParameterScale = event.encryptedParameterScale
    }

    @EventSourcingHandler
    fun evolve(event: ParticipantExecutionPlanDispatchedEvent): ParticipantExecutionPlanState = apply {
        currentState = ParticipantExecutionPlanStateEnum.PlanDispatched
        executionPlanId = event.executionPlanId
        executionSessionId = event.executionSessionId
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        featureSchemaId = event.featureSchemaId
        roundId = event.roundId
        roundNumber = event.roundNumber
        runtimeId = event.runtimeId
        datasetId = event.datasetId
        organizationId = event.organizationId
        personalizationMode = event.personalizationMode
        personalizationScope = event.personalizationScope
        personalizedArtifactPolicy = event.personalizedArtifactPolicy
        personalizationMetric = event.personalizationMetric
        minimumPersonalizationLift = event.minimumPersonalizationLift
        personalizationTargetType = event.personalizationTargetType
        personalizationTargetId = event.personalizationTargetId
        personalizationCohortId = event.personalizationCohortId
        personalizationProfileId = event.personalizationProfileId
        baseModelId = event.baseModelId
        baseModelArtifactUri = event.baseModelArtifactUri
        baseModelRegistryRef = event.baseModelRegistryRef
        modelInputConfig = event.modelInputConfig
        baseModelPlugin = event.baseModelPlugin
        baseModelFormat = event.baseModelFormat
        baseModelArtifactDigest = event.baseModelArtifactDigest
        baseModelSignatureUri = event.baseModelSignatureUri
        personalizedBaseModelId = event.personalizedBaseModelId
        personalizedBaseModelArtifactUri = event.personalizedBaseModelArtifactUri
        personalizedBaseModelArtifactDigest = event.personalizedBaseModelArtifactDigest
        runtimeEngineProfileId = event.runtimeEngineProfileId
        runtimeEngineProfileName = event.runtimeEngineProfileName
        runtimeEnginePluginProfile = event.runtimeEnginePluginProfile
        runtimeEngineImage = event.runtimeEngineImage
        runtimeEngineImageDigest = event.runtimeEngineImageDigest
        secureAggregationRequired = event.secureAggregationRequired
        secureAggregationSessionId = event.secureAggregationSessionId
        encryptionScheme = event.encryptionScheme
        publicKeyVersion = event.publicKeyVersion
        publicKeyRef = event.publicKeyRef
        encryptedParameterScale = event.encryptedParameterScale
    }
}
