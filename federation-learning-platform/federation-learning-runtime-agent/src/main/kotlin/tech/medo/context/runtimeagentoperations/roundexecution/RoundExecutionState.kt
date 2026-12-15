package tech.medo.runtimeagentoperations.roundexecution

import org.axonframework.eventsourcing.annotation.EventCriteriaBuilder
import org.axonframework.eventsourcing.annotation.EventSourcingHandler
import org.axonframework.eventsourcing.annotation.reflection.EntityCreator
import org.axonframework.extension.spring.stereotype.EventSourced
import org.axonframework.messaging.eventstreaming.EventCriteria
import org.axonframework.messaging.eventstreaming.Tag
import tech.medo.runtimeagentoperations.events.ExecutionPlanReceivedEvent
import tech.medo.runtimeagentoperations.events.ExecutionPlanAcceptedEvent
import tech.medo.runtimeagentoperations.events.ExecutionPlanRejectedEvent
import tech.medo.runtimeagentoperations.events.RoundExecutionStartedEvent
import tech.medo.runtimeagentoperations.events.RoundExecutionStartFailedEvent
import tech.medo.runtimeagentoperations.events.RuntimeEngineJobObservedEvent
import tech.medo.runtimeagentoperations.events.RoundExecutionCompletedEvent
import tech.medo.runtimeagentoperations.events.RoundExecutionFailedEvent
import tech.medo.runtimeagentoperations.events.RoundExecutionStartRetryStartedEvent
import tech.medo.runtimeagentoperations.events.RoundExecutionStartRetryFailedEvent
import tech.medo.runtimeagentoperations.events.RoundExecutionRuntimeRetryStartedEvent
import tech.medo.runtimeagentoperations.events.RoundExecutionRuntimeRetryFailedEvent
import tech.medo.runtimeagentoperations.events.AgentLocalModelUpdateSubmittedEvent
import tech.medo.runtimeagentoperations.events.RuntimeEngineJobReleasedEvent
import tech.medo.runtimeagentoperations.events.RuntimeEngineJobReleaseFailedOrSkippedEvent
import tech.medo.runtimeagentoperations.events.RuntimeEngineJobReleaseFailedOrSkippedAfterStartFailureEvent
import tech.medo.runtimeagentoperations.events.RuntimeEngineJobReleaseFailedOrSkippedAfterRetryEvent
import tech.medo.runtimeagentoperations.events.RuntimeEngineJobReleaseFailedOrSkippedAfterRuntimeRetryEvent
import tech.medo.runtimeagentoperations.domain.states.RoundExecutionStateEnum

import java.util.UUID;
import java.math.BigDecimal;


@EventSourced(idType = UUID::class, tagKey = RoundExecutionTags.EXECUTION_PLAN_ID)
class RoundExecutionState @EntityCreator constructor() {

    var currentState: RoundExecutionStateEnum? = null
    var executionPlanId: UUID? = null
    var roundExecutionId: UUID? = null
    var executionSessionId: UUID? = null
    var trainingJobId: UUID? = null
    var trainingRunConfigurationId: UUID? = null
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
    var localExecutionRequirementsSatisfied: Boolean? = null
    var runtimeIdentityMatched: Boolean? = null
    var runtimeDatasetBindingAvailable: Boolean? = null
    var datasetAccessValidated: Boolean? = null
    var baseModelAvailable: Boolean? = null
    var trainingConfigurationSupported: Boolean? = null
    var runtimeResourceAvailable: Boolean? = null
    var runtimeAgentIdle: Boolean? = null
    var rejectionReasons: List<String> = emptyList()
    var runtimeEngineJobId: String? = null
    var failureReason: String? = null
    var observedStatus: String? = null
    var localUpdateArtifactRef: String? = null
    var encryptedUpdateArtifactRef: String? = null
    var encryptedUpdateDigest: String? = null
    var modelUpdateArtifactRef: String? = null
    var modelUpdateArtifactDigest: String? = null
    var updateProtectionType: String? = null
    var metricsArtifactRef: String? = null
    var trainingLoss: BigDecimal? = null
    var personalizedArtifactAvailable: Boolean? = null
    var personalizedModelId: UUID? = null
    var personalizedModelArtifactRef: String? = null
    var personalizedModelArtifactDigest: String? = null
    var personalizedMetricsArtifactRef: String? = null
    var personalizedAccuracy: BigDecimal? = null
    var personalizationLift: BigDecimal? = null
    var retryReason: String? = null
    var modelUpdateSubmissionId: UUID? = null
    var localModelId: UUID? = null
    var updateArtifactId: UUID? = null
    var artifactRef: String? = null
    var artifactDigest: String? = null
    var runtimeEngineReleaseFailureReason: String? = null

    @EventSourcingHandler
    fun evolve(event: ExecutionPlanReceivedEvent): RoundExecutionState = apply {
        currentState = RoundExecutionStateEnum.PlanReceived
        executionPlanId = event.executionPlanId
        roundExecutionId = event.roundExecutionId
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

    @EventSourcingHandler
    fun evolve(event: ExecutionPlanAcceptedEvent): RoundExecutionState = apply {
        currentState = RoundExecutionStateEnum.PlanAccepted
        executionPlanId = event.executionPlanId
        roundExecutionId = event.roundExecutionId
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
        localExecutionRequirementsSatisfied = event.localExecutionRequirementsSatisfied
        runtimeIdentityMatched = event.runtimeIdentityMatched
        runtimeDatasetBindingAvailable = event.runtimeDatasetBindingAvailable
        datasetAccessValidated = event.datasetAccessValidated
        baseModelAvailable = event.baseModelAvailable
        trainingConfigurationSupported = event.trainingConfigurationSupported
        runtimeResourceAvailable = event.runtimeResourceAvailable
        runtimeAgentIdle = event.runtimeAgentIdle
    }

    @EventSourcingHandler
    fun evolve(event: ExecutionPlanRejectedEvent): RoundExecutionState = apply {
        executionPlanId = event.executionPlanId
        roundExecutionId = event.roundExecutionId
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
        localExecutionRequirementsSatisfied = event.localExecutionRequirementsSatisfied
        runtimeIdentityMatched = event.runtimeIdentityMatched
        runtimeDatasetBindingAvailable = event.runtimeDatasetBindingAvailable
        datasetAccessValidated = event.datasetAccessValidated
        baseModelAvailable = event.baseModelAvailable
        trainingConfigurationSupported = event.trainingConfigurationSupported
        runtimeResourceAvailable = event.runtimeResourceAvailable
        runtimeAgentIdle = event.runtimeAgentIdle
        rejectionReasons = event.rejectionReasons
    }

    @EventSourcingHandler
    fun evolve(event: RoundExecutionStartedEvent): RoundExecutionState = apply {
        currentState = RoundExecutionStateEnum.Running
        roundExecutionId = event.roundExecutionId
        executionSessionId = event.executionSessionId
        executionPlanId = event.executionPlanId
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        roundId = event.roundId
        roundNumber = event.roundNumber
        runtimeId = event.runtimeId
        datasetId = event.datasetId
        organizationId = event.organizationId
        featureSchemaId = event.featureSchemaId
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
        runtimeEngineJobId = event.runtimeEngineJobId
    }

    @EventSourcingHandler
    fun evolve(event: RoundExecutionStartFailedEvent): RoundExecutionState = apply {
        currentState = RoundExecutionStateEnum.StartFailed
        roundExecutionId = event.roundExecutionId
        executionSessionId = event.executionSessionId
        executionPlanId = event.executionPlanId
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        roundId = event.roundId
        roundNumber = event.roundNumber
        runtimeId = event.runtimeId
        datasetId = event.datasetId
        organizationId = event.organizationId
        featureSchemaId = event.featureSchemaId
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
        runtimeEngineJobId = event.runtimeEngineJobId
        failureReason = event.failureReason
    }

    @EventSourcingHandler
    fun evolve(event: RuntimeEngineJobObservedEvent): RoundExecutionState = apply {
        roundExecutionId = event.roundExecutionId
        executionSessionId = event.executionSessionId
        executionPlanId = event.executionPlanId
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        roundId = event.roundId
        roundNumber = event.roundNumber
        runtimeId = event.runtimeId
        organizationId = event.organizationId
        featureSchemaId = event.featureSchemaId
        personalizationMode = event.personalizationMode
        personalizationScope = event.personalizationScope
        personalizedArtifactPolicy = event.personalizedArtifactPolicy
        personalizationMetric = event.personalizationMetric
        minimumPersonalizationLift = event.minimumPersonalizationLift
        personalizationTargetType = event.personalizationTargetType
        personalizationTargetId = event.personalizationTargetId
        personalizationCohortId = event.personalizationCohortId
        personalizationProfileId = event.personalizationProfileId
        runtimeEngineJobId = event.runtimeEngineJobId
        secureAggregationRequired = event.secureAggregationRequired
        secureAggregationSessionId = event.secureAggregationSessionId
        encryptionScheme = event.encryptionScheme
        publicKeyVersion = event.publicKeyVersion
        observedStatus = event.observedStatus
        failureReason = event.failureReason
        localUpdateArtifactRef = event.localUpdateArtifactRef
        encryptedUpdateArtifactRef = event.encryptedUpdateArtifactRef
        encryptedUpdateDigest = event.encryptedUpdateDigest
        modelUpdateArtifactRef = event.modelUpdateArtifactRef
        modelUpdateArtifactDigest = event.modelUpdateArtifactDigest
        updateProtectionType = event.updateProtectionType
        metricsArtifactRef = event.metricsArtifactRef
        trainingLoss = event.trainingLoss
        personalizedArtifactAvailable = event.personalizedArtifactAvailable
        personalizedModelId = event.personalizedModelId
        personalizedModelArtifactRef = event.personalizedModelArtifactRef
        personalizedModelArtifactDigest = event.personalizedModelArtifactDigest
        personalizedMetricsArtifactRef = event.personalizedMetricsArtifactRef
        personalizedAccuracy = event.personalizedAccuracy
        personalizationLift = event.personalizationLift
    }

    @EventSourcingHandler
    fun evolve(event: RoundExecutionCompletedEvent): RoundExecutionState = apply {
        currentState = RoundExecutionStateEnum.Completed
        roundExecutionId = event.roundExecutionId
        executionSessionId = event.executionSessionId
        executionPlanId = event.executionPlanId
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        roundId = event.roundId
        roundNumber = event.roundNumber
        runtimeId = event.runtimeId
        organizationId = event.organizationId
        featureSchemaId = event.featureSchemaId
        personalizationMode = event.personalizationMode
        personalizationScope = event.personalizationScope
        personalizedArtifactPolicy = event.personalizedArtifactPolicy
        personalizationMetric = event.personalizationMetric
        minimumPersonalizationLift = event.minimumPersonalizationLift
        personalizationTargetType = event.personalizationTargetType
        personalizationTargetId = event.personalizationTargetId
        personalizationCohortId = event.personalizationCohortId
        personalizationProfileId = event.personalizationProfileId
        runtimeEngineJobId = event.runtimeEngineJobId
        secureAggregationRequired = event.secureAggregationRequired
        secureAggregationSessionId = event.secureAggregationSessionId
        encryptionScheme = event.encryptionScheme
        publicKeyVersion = event.publicKeyVersion
        localUpdateArtifactRef = event.localUpdateArtifactRef
        encryptedUpdateArtifactRef = event.encryptedUpdateArtifactRef
        encryptedUpdateDigest = event.encryptedUpdateDigest
        modelUpdateArtifactRef = event.modelUpdateArtifactRef
        modelUpdateArtifactDigest = event.modelUpdateArtifactDigest
        updateProtectionType = event.updateProtectionType
        metricsArtifactRef = event.metricsArtifactRef
        trainingLoss = event.trainingLoss
        personalizedArtifactAvailable = event.personalizedArtifactAvailable
        personalizedModelId = event.personalizedModelId
        personalizedModelArtifactRef = event.personalizedModelArtifactRef
        personalizedModelArtifactDigest = event.personalizedModelArtifactDigest
        personalizedMetricsArtifactRef = event.personalizedMetricsArtifactRef
        personalizedAccuracy = event.personalizedAccuracy
        personalizationLift = event.personalizationLift
    }

    @EventSourcingHandler
    fun evolve(event: RoundExecutionFailedEvent): RoundExecutionState = apply {
        currentState = RoundExecutionStateEnum.Failed
        roundExecutionId = event.roundExecutionId
        executionSessionId = event.executionSessionId
        executionPlanId = event.executionPlanId
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        roundId = event.roundId
        roundNumber = event.roundNumber
        runtimeId = event.runtimeId
        organizationId = event.organizationId
        featureSchemaId = event.featureSchemaId
        runtimeEngineJobId = event.runtimeEngineJobId
        failureReason = event.failureReason
    }

    @EventSourcingHandler
    fun evolve(event: RoundExecutionStartRetryStartedEvent): RoundExecutionState = apply {
        currentState = RoundExecutionStateEnum.Running
        roundExecutionId = event.roundExecutionId
        executionSessionId = event.executionSessionId
        executionPlanId = event.executionPlanId
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        roundId = event.roundId
        roundNumber = event.roundNumber
        runtimeId = event.runtimeId
        datasetId = event.datasetId
        organizationId = event.organizationId
        featureSchemaId = event.featureSchemaId
        baseModelId = event.baseModelId
        runtimeEngineJobId = event.runtimeEngineJobId
        personalizationMode = event.personalizationMode
        personalizationScope = event.personalizationScope
        personalizedArtifactPolicy = event.personalizedArtifactPolicy
        personalizationMetric = event.personalizationMetric
        minimumPersonalizationLift = event.minimumPersonalizationLift
        personalizationTargetType = event.personalizationTargetType
        personalizationTargetId = event.personalizationTargetId
        personalizationCohortId = event.personalizationCohortId
        personalizationProfileId = event.personalizationProfileId
        secureAggregationRequired = event.secureAggregationRequired
        secureAggregationSessionId = event.secureAggregationSessionId
        encryptionScheme = event.encryptionScheme
        publicKeyVersion = event.publicKeyVersion
        retryReason = event.retryReason
    }

    @EventSourcingHandler
    fun evolve(event: RoundExecutionStartRetryFailedEvent): RoundExecutionState = apply {
        currentState = RoundExecutionStateEnum.StartFailed
        roundExecutionId = event.roundExecutionId
        executionSessionId = event.executionSessionId
        executionPlanId = event.executionPlanId
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        roundId = event.roundId
        roundNumber = event.roundNumber
        runtimeId = event.runtimeId
        datasetId = event.datasetId
        organizationId = event.organizationId
        featureSchemaId = event.featureSchemaId
        baseModelId = event.baseModelId
        runtimeEngineJobId = event.runtimeEngineJobId
        retryReason = event.retryReason
        failureReason = event.failureReason
    }

    @EventSourcingHandler
    fun evolve(event: RoundExecutionRuntimeRetryStartedEvent): RoundExecutionState = apply {
        currentState = RoundExecutionStateEnum.Running
        roundExecutionId = event.roundExecutionId
        executionSessionId = event.executionSessionId
        executionPlanId = event.executionPlanId
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        roundId = event.roundId
        roundNumber = event.roundNumber
        runtimeId = event.runtimeId
        datasetId = event.datasetId
        organizationId = event.organizationId
        featureSchemaId = event.featureSchemaId
        baseModelId = event.baseModelId
        runtimeEngineJobId = event.runtimeEngineJobId
        personalizationMode = event.personalizationMode
        personalizationScope = event.personalizationScope
        personalizedArtifactPolicy = event.personalizedArtifactPolicy
        personalizationMetric = event.personalizationMetric
        minimumPersonalizationLift = event.minimumPersonalizationLift
        personalizationTargetType = event.personalizationTargetType
        personalizationTargetId = event.personalizationTargetId
        personalizationCohortId = event.personalizationCohortId
        personalizationProfileId = event.personalizationProfileId
        secureAggregationRequired = event.secureAggregationRequired
        secureAggregationSessionId = event.secureAggregationSessionId
        encryptionScheme = event.encryptionScheme
        publicKeyVersion = event.publicKeyVersion
        retryReason = event.retryReason
    }

    @EventSourcingHandler
    fun evolve(event: RoundExecutionRuntimeRetryFailedEvent): RoundExecutionState = apply {
        currentState = RoundExecutionStateEnum.Failed
        roundExecutionId = event.roundExecutionId
        executionSessionId = event.executionSessionId
        executionPlanId = event.executionPlanId
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        roundId = event.roundId
        roundNumber = event.roundNumber
        runtimeId = event.runtimeId
        datasetId = event.datasetId
        organizationId = event.organizationId
        featureSchemaId = event.featureSchemaId
        baseModelId = event.baseModelId
        runtimeEngineJobId = event.runtimeEngineJobId
        retryReason = event.retryReason
        failureReason = event.failureReason
    }

    @EventSourcingHandler
    fun evolve(event: AgentLocalModelUpdateSubmittedEvent): RoundExecutionState = apply {
        currentState = RoundExecutionStateEnum.UpdateSubmitted
        modelUpdateSubmissionId = event.modelUpdateSubmissionId
        executionSessionId = event.executionSessionId
        executionPlanId = event.executionPlanId
        roundExecutionId = event.roundExecutionId
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        roundId = event.roundId
        runtimeId = event.runtimeId
        featureSchemaId = event.featureSchemaId
        personalizationMode = event.personalizationMode
        personalizationScope = event.personalizationScope
        personalizedArtifactPolicy = event.personalizedArtifactPolicy
        personalizationMetric = event.personalizationMetric
        minimumPersonalizationLift = event.minimumPersonalizationLift
        personalizationTargetType = event.personalizationTargetType
        personalizationTargetId = event.personalizationTargetId
        personalizationCohortId = event.personalizationCohortId
        personalizationProfileId = event.personalizationProfileId
        secureAggregationRequired = event.secureAggregationRequired
        secureAggregationSessionId = event.secureAggregationSessionId
        encryptionScheme = event.encryptionScheme
        publicKeyVersion = event.publicKeyVersion
        runtimeEngineJobId = event.runtimeEngineJobId
        localModelId = event.localModelId
        updateArtifactId = event.updateArtifactId
        artifactRef = event.artifactRef
        artifactDigest = event.artifactDigest
        updateProtectionType = event.updateProtectionType
        trainingLoss = event.trainingLoss
        personalizedArtifactAvailable = event.personalizedArtifactAvailable
        personalizedModelId = event.personalizedModelId
        personalizedModelArtifactRef = event.personalizedModelArtifactRef
        personalizedModelArtifactDigest = event.personalizedModelArtifactDigest
        personalizedMetricsArtifactRef = event.personalizedMetricsArtifactRef
        personalizedAccuracy = event.personalizedAccuracy
        personalizationLift = event.personalizationLift
    }

    @EventSourcingHandler
    fun evolve(event: RuntimeEngineJobReleasedEvent): RoundExecutionState = apply {
        currentState = RoundExecutionStateEnum.RuntimeEngineReleased
        roundExecutionId = event.roundExecutionId
        runtimeEngineJobId = event.runtimeEngineJobId
    }

    @EventSourcingHandler
    fun evolve(event: RuntimeEngineJobReleaseFailedOrSkippedEvent): RoundExecutionState = apply {
        roundExecutionId = event.roundExecutionId
        runtimeEngineJobId = event.runtimeEngineJobId
        runtimeEngineReleaseFailureReason = event.runtimeEngineReleaseFailureReason
    }

    @EventSourcingHandler
    fun evolve(event: RuntimeEngineJobReleaseFailedOrSkippedAfterStartFailureEvent): RoundExecutionState = apply {
        roundExecutionId = event.roundExecutionId
        runtimeEngineJobId = event.runtimeEngineJobId
        runtimeEngineReleaseFailureReason = event.runtimeEngineReleaseFailureReason
    }

    @EventSourcingHandler
    fun evolve(event: RuntimeEngineJobReleaseFailedOrSkippedAfterRetryEvent): RoundExecutionState = apply {
        roundExecutionId = event.roundExecutionId
        runtimeEngineJobId = event.runtimeEngineJobId
        runtimeEngineReleaseFailureReason = event.runtimeEngineReleaseFailureReason
    }

    @EventSourcingHandler
    fun evolve(event: RuntimeEngineJobReleaseFailedOrSkippedAfterRuntimeRetryEvent): RoundExecutionState = apply {
        roundExecutionId = event.roundExecutionId
        runtimeEngineJobId = event.runtimeEngineJobId
        runtimeEngineReleaseFailureReason = event.runtimeEngineReleaseFailureReason
    }
}
