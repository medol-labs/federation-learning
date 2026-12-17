package tech.medo.trainingorchestration.traininground

import org.axonframework.eventsourcing.annotation.EventCriteriaBuilder
import org.axonframework.eventsourcing.annotation.EventSourcingHandler
import org.axonframework.eventsourcing.annotation.reflection.EntityCreator
import org.axonframework.extension.spring.stereotype.EventSourced
import org.axonframework.messaging.eventstreaming.EventCriteria
import org.axonframework.messaging.eventstreaming.Tag
import tech.medo.trainingorchestration.events.TrainingRoundParticipantsSelectedEvent
import tech.medo.trainingorchestration.events.TrainingRoundParticipantSelectionFailedEvent
import tech.medo.trainingorchestration.events.TrainingRoundParticipantSelectionRetryRequestedEvent
import tech.medo.trainingorchestration.events.TrainingRoundStartedEvent
import tech.medo.trainingorchestration.events.TrainingRoundStartFailedEvent
import tech.medo.trainingorchestration.events.ModelUpdateSubmissionReceivedEvent
import tech.medo.trainingorchestration.events.ModelUpdateSubmissionAcceptedEvent
import tech.medo.trainingorchestration.events.ModelUpdateSubmissionRejectedEvent
import tech.medo.trainingorchestration.events.HistoricalRoundUpdateDispositionRecordedEvent
import tech.medo.trainingorchestration.events.PlainModelAggregationCompletedEvent
import tech.medo.trainingorchestration.events.PlainModelAggregationFailedEvent
import tech.medo.trainingorchestration.events.SecureAggregationRequestedEvent
import tech.medo.trainingorchestration.events.GlobalModelUpdatedEvent
import tech.medo.trainingorchestration.events.GlobalModelEvaluationSubmittedEvent
import tech.medo.trainingorchestration.events.GlobalModelEvaluationFailedEvent
import tech.medo.trainingorchestration.events.GlobalModelEvaluationRetryRequestedEvent
import tech.medo.trainingorchestration.events.TrainingRoundCompletedEvent
import tech.medo.trainingorchestration.events.TrainingRoundFailedEvent
import tech.medo.trainingorchestration.events.HistoricalTrainingRoundRecoveredEvent
import tech.medo.trainingorchestration.domain.states.TrainingRoundStateEnum

import java.util.UUID;
import java.math.BigDecimal;
import tech.medo.trainingorchestration.domain.types.TrainingRoundParticipant;
import tech.medo.trainingorchestration.domain.types.RoundSubmissionLedger;
import tech.medo.trainingorchestration.domain.types.GlobalEvaluationMetrics;


@EventSourced(idType = UUID::class, tagKey = TrainingRoundTags.ROUND_ID)
class TrainingRoundState @EntityCreator constructor() {

    var currentState: TrainingRoundStateEnum? = null
    var trainingJobId: UUID? = null
    var previousRoundNumber: Int? = null
    var federationId: UUID? = null
    var federationName: String? = null
    var trainingRunConfigurationId: UUID? = null
    var configurationName: String? = null
    var featureSchemaId: UUID? = null
    var featureDomain: String? = null
    var featureSchemaVersion: String? = null
    var trainingJobObjective: String? = null
    var roundId: UUID? = null
    var roundNumber: Int? = null
    var maxRounds: Int? = null
    var minimumAccuracy: BigDecimal? = null
    var aggregationAlgorithm: String? = null
    var personalizationMode: String? = null
    var personalizationScope: String? = null
    var personalizedArtifactPolicy: String? = null
    var personalizationMetric: String? = null
    var minimumPersonalizationLift: BigDecimal? = null
    var minimumNodesPerRound: Int? = null
    var secureAggregationRequired: Boolean? = null
    var selectedOrganizationIds: List<UUID> = emptyList()
    var selectedRuntimeIds: List<UUID> = emptyList()
    var selectedParticipants: List<TrainingRoundParticipant> = emptyList()
    var selectedOrganizationCount: Int? = null
    var selectedRuntimeCount: Int? = null
    var failureReason: String? = null
    var secureAggregationSessionId: UUID? = null
    var encryptionScheme: String? = null
    var publicKeyVersion: String? = null
    var publicKeyRef: String? = null
    var encryptedParameterScale: Int? = null
    var submissionLedger: RoundSubmissionLedger? = null
    var modelUpdateSubmissionId: UUID? = null
    var executionSessionId: UUID? = null
    var executionPlanId: UUID? = null
    var roundExecutionId: UUID? = null
    var runtimeId: UUID? = null
    var personalizationTargetType: String? = null
    var personalizationTargetId: UUID? = null
    var personalizationCohortId: UUID? = null
    var personalizationProfileId: UUID? = null
    var localModelId: UUID? = null
    var updateArtifactId: UUID? = null
    var artifactRef: String? = null
    var artifactDigest: String? = null
    var updateProtectionType: String? = null
    var trainingLoss: BigDecimal? = null
    var personalizedArtifactAvailable: Boolean? = null
    var personalizedModelId: UUID? = null
    var personalizedModelArtifactRef: String? = null
    var personalizedModelArtifactDigest: String? = null
    var personalizedMetricsArtifactRef: String? = null
    var personalizedAccuracy: BigDecimal? = null
    var personalizationLift: BigDecimal? = null
    var anomalyScore: BigDecimal? = null
    var acceptedModelUpdateCount: Int? = null
    var acceptedRuntimeIds: List<UUID> = emptyList()
    var acceptedModelUpdateArtifactRefs: List<String> = emptyList()
    var requiredModelUpdateCount: Int? = null
    var plainAggregationReady: Boolean? = null
    var rejectionReason: String? = null
    var canonicalRoundId: UUID? = null
    var recoveryDigest: String? = null
    var reconciledRejectionIds: List<UUID> = emptyList()
    var modelPlugin: String? = null
    var aggregatedModelId: UUID? = null
    var aggregatedModelName: String? = null
    var aggregatedModelVersion: String? = null
    var aggregatedModelDescription: String? = null
    var modelSourceType: String? = null
    var aggregatedModelArtifactUri: String? = null
    var aggregatedModelRegistryRef: String? = null
    var modelFormat: String? = null
    var modelArtifactDigest: String? = null
    var aggregatedModelSignatureUri: String? = null
    var aggregatedModelSizeBytes: Int? = null
    var requiredParticipantCount: Int? = null
    var globalAccuracy: BigDecimal? = null
    var globalFairnessScore: BigDecimal? = null
    var validationDatasetVersion: String? = null
    var validationDatasetDigest: String? = null
    var evaluatedSampleCount: Int? = null
    var evaluationTaskType: String? = null
    var evaluationMetrics: GlobalEvaluationMetrics? = null
    var truePositiveCount: Int? = null
    var trueNegativeCount: Int? = null
    var falsePositiveCount: Int? = null
    var falseNegativeCount: Int? = null
    var evaluationFailures: Int? = null
    var evaluationRetryAllowed: Boolean? = null
    var nextRoundId: UUID? = null
    var trainingStopped: Boolean? = null
    var stopReason: String? = null
    var selectionMetric: String? = null
    var bestScore: BigDecimal? = null
    var bestIteration: Int? = null
    var bestEvaluationId: UUID? = null
    var bestModelId: UUID? = null
    var bestCheckpointDigest: String? = null
    var bestAccuracy: BigDecimal? = null
    var recoverySubmissionIds: List<UUID> = emptyList()

    @EventSourcingHandler
    fun evolve(event: TrainingRoundParticipantsSelectedEvent): TrainingRoundState = apply {
        currentState = TrainingRoundStateEnum.ParticipantsSelected
        trainingJobId = event.trainingJobId
        previousRoundNumber = event.previousRoundNumber
        federationId = event.federationId
        federationName = event.federationName
        trainingRunConfigurationId = event.trainingRunConfigurationId
        configurationName = event.configurationName
        featureSchemaId = event.featureSchemaId
        featureDomain = event.featureDomain
        featureSchemaVersion = event.featureSchemaVersion
        trainingJobObjective = event.trainingJobObjective
        roundId = event.roundId
        roundNumber = event.roundNumber
        maxRounds = event.maxRounds
        minimumAccuracy = event.minimumAccuracy
        aggregationAlgorithm = event.aggregationAlgorithm
        personalizationMode = event.personalizationMode
        personalizationScope = event.personalizationScope
        personalizedArtifactPolicy = event.personalizedArtifactPolicy
        personalizationMetric = event.personalizationMetric
        minimumPersonalizationLift = event.minimumPersonalizationLift
        minimumNodesPerRound = event.minimumNodesPerRound
        secureAggregationRequired = event.secureAggregationRequired
        selectedOrganizationIds = event.selectedOrganizationIds
        selectedRuntimeIds = event.selectedRuntimeIds
        selectedParticipants = event.selectedParticipants
        selectedOrganizationCount = event.selectedOrganizationCount
        selectedRuntimeCount = event.selectedRuntimeCount
    }

    @EventSourcingHandler
    fun evolve(event: TrainingRoundParticipantSelectionFailedEvent): TrainingRoundState = apply {
        trainingJobId = event.trainingJobId
        previousRoundNumber = event.previousRoundNumber
        federationId = event.federationId
        federationName = event.federationName
        trainingRunConfigurationId = event.trainingRunConfigurationId
        configurationName = event.configurationName
        featureSchemaId = event.featureSchemaId
        featureDomain = event.featureDomain
        featureSchemaVersion = event.featureSchemaVersion
        trainingJobObjective = event.trainingJobObjective
        roundId = event.roundId
        roundNumber = event.roundNumber
        maxRounds = event.maxRounds
        minimumAccuracy = event.minimumAccuracy
        aggregationAlgorithm = event.aggregationAlgorithm
        personalizationMode = event.personalizationMode
        personalizationScope = event.personalizationScope
        personalizedArtifactPolicy = event.personalizedArtifactPolicy
        personalizationMetric = event.personalizationMetric
        minimumPersonalizationLift = event.minimumPersonalizationLift
        minimumNodesPerRound = event.minimumNodesPerRound
        secureAggregationRequired = event.secureAggregationRequired
        selectedOrganizationIds = event.selectedOrganizationIds
        selectedRuntimeIds = event.selectedRuntimeIds
        selectedParticipants = event.selectedParticipants
        selectedOrganizationCount = event.selectedOrganizationCount
        selectedRuntimeCount = event.selectedRuntimeCount
        failureReason = event.failureReason
    }

    @EventSourcingHandler
    fun evolve(event: TrainingRoundParticipantSelectionRetryRequestedEvent): TrainingRoundState = apply {
        trainingJobId = event.trainingJobId
        roundId = event.roundId
        previousRoundNumber = event.previousRoundNumber
        federationId = event.federationId
        federationName = event.federationName
        trainingRunConfigurationId = event.trainingRunConfigurationId
        configurationName = event.configurationName
        featureSchemaId = event.featureSchemaId
        featureDomain = event.featureDomain
        featureSchemaVersion = event.featureSchemaVersion
        trainingJobObjective = event.trainingJobObjective
    }

    @EventSourcingHandler
    fun evolve(event: TrainingRoundStartedEvent): TrainingRoundState = apply {
        currentState = TrainingRoundStateEnum.Running
        trainingJobId = event.trainingJobId
        federationId = event.federationId
        federationName = event.federationName
        trainingRunConfigurationId = event.trainingRunConfigurationId
        configurationName = event.configurationName
        trainingJobObjective = event.trainingJobObjective
        featureSchemaId = event.featureSchemaId
        featureDomain = event.featureDomain
        featureSchemaVersion = event.featureSchemaVersion
        roundId = event.roundId
        roundNumber = event.roundNumber
        selectedOrganizationIds = event.selectedOrganizationIds
        selectedRuntimeIds = event.selectedRuntimeIds
        selectedParticipants = event.selectedParticipants
        selectedOrganizationCount = event.selectedOrganizationCount
        selectedRuntimeCount = event.selectedRuntimeCount
        minimumNodesPerRound = event.minimumNodesPerRound
        maxRounds = event.maxRounds
        minimumAccuracy = event.minimumAccuracy
        aggregationAlgorithm = event.aggregationAlgorithm
        personalizationMode = event.personalizationMode
        personalizationScope = event.personalizationScope
        personalizedArtifactPolicy = event.personalizedArtifactPolicy
        personalizationMetric = event.personalizationMetric
        minimumPersonalizationLift = event.minimumPersonalizationLift
        secureAggregationRequired = event.secureAggregationRequired
        secureAggregationSessionId = event.secureAggregationSessionId
        encryptionScheme = event.encryptionScheme
        publicKeyVersion = event.publicKeyVersion
        publicKeyRef = event.publicKeyRef
        encryptedParameterScale = event.encryptedParameterScale
    }

    @EventSourcingHandler
    fun evolve(event: TrainingRoundStartFailedEvent): TrainingRoundState = apply {
        trainingJobId = event.trainingJobId
        federationId = event.federationId
        federationName = event.federationName
        trainingRunConfigurationId = event.trainingRunConfigurationId
        configurationName = event.configurationName
        trainingJobObjective = event.trainingJobObjective
        featureSchemaId = event.featureSchemaId
        featureDomain = event.featureDomain
        featureSchemaVersion = event.featureSchemaVersion
        roundId = event.roundId
        roundNumber = event.roundNumber
        selectedOrganizationIds = event.selectedOrganizationIds
        selectedRuntimeIds = event.selectedRuntimeIds
        selectedParticipants = event.selectedParticipants
        selectedOrganizationCount = event.selectedOrganizationCount
        selectedRuntimeCount = event.selectedRuntimeCount
        minimumNodesPerRound = event.minimumNodesPerRound
        maxRounds = event.maxRounds
        minimumAccuracy = event.minimumAccuracy
        personalizationMode = event.personalizationMode
        personalizationScope = event.personalizationScope
        personalizedArtifactPolicy = event.personalizedArtifactPolicy
        personalizationMetric = event.personalizationMetric
        minimumPersonalizationLift = event.minimumPersonalizationLift
        secureAggregationRequired = event.secureAggregationRequired
        secureAggregationSessionId = event.secureAggregationSessionId
        encryptionScheme = event.encryptionScheme
        publicKeyVersion = event.publicKeyVersion
        publicKeyRef = event.publicKeyRef
        encryptedParameterScale = event.encryptedParameterScale
        failureReason = event.failureReason
    }

    @EventSourcingHandler
    fun evolve(event: ModelUpdateSubmissionReceivedEvent): TrainingRoundState = apply {
        submissionLedger = event.submissionLedger
        modelUpdateSubmissionId = event.modelUpdateSubmissionId
        executionSessionId = event.executionSessionId
        executionPlanId = event.executionPlanId
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        roundId = event.roundId
        roundExecutionId = event.roundExecutionId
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
    fun evolve(event: ModelUpdateSubmissionAcceptedEvent): TrainingRoundState = apply {
        modelUpdateSubmissionId = event.modelUpdateSubmissionId
        executionSessionId = event.executionSessionId
        executionPlanId = event.executionPlanId
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        trainingJobObjective = event.trainingJobObjective
        roundId = event.roundId
        roundNumber = event.roundNumber
        maxRounds = event.maxRounds
        minimumAccuracy = event.minimumAccuracy
        aggregationAlgorithm = event.aggregationAlgorithm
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
        updateArtifactId = event.updateArtifactId
        artifactRef = event.artifactRef
        artifactDigest = event.artifactDigest
        updateProtectionType = event.updateProtectionType
        personalizedArtifactAvailable = event.personalizedArtifactAvailable
        personalizedModelId = event.personalizedModelId
        personalizedModelArtifactRef = event.personalizedModelArtifactRef
        personalizedModelArtifactDigest = event.personalizedModelArtifactDigest
        personalizedMetricsArtifactRef = event.personalizedMetricsArtifactRef
        personalizedAccuracy = event.personalizedAccuracy
        personalizationLift = event.personalizationLift
        anomalyScore = event.anomalyScore
        acceptedModelUpdateCount = event.acceptedModelUpdateCount
        acceptedRuntimeIds = event.acceptedRuntimeIds
        acceptedModelUpdateArtifactRefs = event.acceptedModelUpdateArtifactRefs
        minimumNodesPerRound = event.minimumNodesPerRound
        requiredModelUpdateCount = event.requiredModelUpdateCount
        plainAggregationReady = event.plainAggregationReady
    }

    @EventSourcingHandler
    fun evolve(event: ModelUpdateSubmissionRejectedEvent): TrainingRoundState = apply {
        modelUpdateSubmissionId = event.modelUpdateSubmissionId
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        roundId = event.roundId
        runtimeId = event.runtimeId
        updateArtifactId = event.updateArtifactId
        anomalyScore = event.anomalyScore
        rejectionReason = event.rejectionReason
    }

    @EventSourcingHandler
    fun evolve(event: HistoricalRoundUpdateDispositionRecordedEvent): TrainingRoundState = apply {
        modelUpdateSubmissionId = event.modelUpdateSubmissionId
        trainingJobId = event.trainingJobId
        roundId = event.roundId
        canonicalRoundId = event.canonicalRoundId
        runtimeId = event.runtimeId
        updateArtifactId = event.updateArtifactId
        artifactDigest = event.artifactDigest
        recoveryDigest = event.recoveryDigest
        reconciledRejectionIds = event.reconciledRejectionIds
    }

    @EventSourcingHandler
    fun evolve(event: PlainModelAggregationCompletedEvent): TrainingRoundState = apply {
        currentState = TrainingRoundStateEnum.Completed
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        trainingJobObjective = event.trainingJobObjective
        featureSchemaId = event.featureSchemaId
        roundId = event.roundId
        roundNumber = event.roundNumber
        maxRounds = event.maxRounds
        minimumAccuracy = event.minimumAccuracy
        modelPlugin = event.modelPlugin
        aggregatedModelId = event.aggregatedModelId
        aggregatedModelName = event.aggregatedModelName
        aggregatedModelVersion = event.aggregatedModelVersion
        aggregatedModelDescription = event.aggregatedModelDescription
        modelSourceType = event.modelSourceType
        aggregatedModelArtifactUri = event.aggregatedModelArtifactUri
        aggregatedModelRegistryRef = event.aggregatedModelRegistryRef
        modelFormat = event.modelFormat
        modelArtifactDigest = event.modelArtifactDigest
        aggregatedModelSignatureUri = event.aggregatedModelSignatureUri
        aggregatedModelSizeBytes = event.aggregatedModelSizeBytes
    }

    @EventSourcingHandler
    fun evolve(event: PlainModelAggregationFailedEvent): TrainingRoundState = apply {
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        trainingJobObjective = event.trainingJobObjective
        featureSchemaId = event.featureSchemaId
        roundId = event.roundId
        roundNumber = event.roundNumber
        selectedRuntimeCount = event.selectedRuntimeCount
        minimumNodesPerRound = event.minimumNodesPerRound
        failureReason = event.failureReason
    }

    @EventSourcingHandler
    fun evolve(event: SecureAggregationRequestedEvent): TrainingRoundState = apply {
        trainingJobId = event.trainingJobId
        federationId = event.federationId
        federationName = event.federationName
        trainingRunConfigurationId = event.trainingRunConfigurationId
        configurationName = event.configurationName
        trainingJobObjective = event.trainingJobObjective
        featureSchemaId = event.featureSchemaId
        featureDomain = event.featureDomain
        featureSchemaVersion = event.featureSchemaVersion
        roundId = event.roundId
        roundNumber = event.roundNumber
        requiredParticipantCount = event.requiredParticipantCount
        selectedOrganizationIds = event.selectedOrganizationIds
        selectedRuntimeIds = event.selectedRuntimeIds
        selectedOrganizationCount = event.selectedOrganizationCount
        selectedRuntimeCount = event.selectedRuntimeCount
        minimumNodesPerRound = event.minimumNodesPerRound
        maxRounds = event.maxRounds
        minimumAccuracy = event.minimumAccuracy
        aggregationAlgorithm = event.aggregationAlgorithm
        personalizationMode = event.personalizationMode
        personalizationScope = event.personalizationScope
        personalizedArtifactPolicy = event.personalizedArtifactPolicy
        personalizationMetric = event.personalizationMetric
        minimumPersonalizationLift = event.minimumPersonalizationLift
        secureAggregationRequired = event.secureAggregationRequired
    }

    @EventSourcingHandler
    fun evolve(event: GlobalModelUpdatedEvent): TrainingRoundState = apply {
        currentState = TrainingRoundStateEnum.EvaluatingGlobalModel
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        trainingJobObjective = event.trainingJobObjective
        featureSchemaId = event.featureSchemaId
        roundId = event.roundId
        roundNumber = event.roundNumber
        maxRounds = event.maxRounds
        minimumAccuracy = event.minimumAccuracy
        secureAggregationSessionId = event.secureAggregationSessionId
        modelPlugin = event.modelPlugin
        aggregatedModelId = event.aggregatedModelId
        aggregatedModelName = event.aggregatedModelName
        aggregatedModelVersion = event.aggregatedModelVersion
        aggregatedModelDescription = event.aggregatedModelDescription
        modelSourceType = event.modelSourceType
        aggregatedModelArtifactUri = event.aggregatedModelArtifactUri
        aggregatedModelRegistryRef = event.aggregatedModelRegistryRef
        modelFormat = event.modelFormat
        modelArtifactDigest = event.modelArtifactDigest
        aggregatedModelSignatureUri = event.aggregatedModelSignatureUri
        aggregatedModelSizeBytes = event.aggregatedModelSizeBytes
    }

    @EventSourcingHandler
    fun evolve(event: GlobalModelEvaluationSubmittedEvent): TrainingRoundState = apply {
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        trainingJobObjective = event.trainingJobObjective
        featureSchemaId = event.featureSchemaId
        roundId = event.roundId
        roundNumber = event.roundNumber
        maxRounds = event.maxRounds
        minimumAccuracy = event.minimumAccuracy
        aggregatedModelId = event.aggregatedModelId
        modelPlugin = event.modelPlugin
        aggregatedModelArtifactUri = event.aggregatedModelArtifactUri
        aggregatedModelRegistryRef = event.aggregatedModelRegistryRef
        modelFormat = event.modelFormat
        modelArtifactDigest = event.modelArtifactDigest
        aggregatedModelSignatureUri = event.aggregatedModelSignatureUri
        globalAccuracy = event.globalAccuracy
        globalFairnessScore = event.globalFairnessScore
        validationDatasetVersion = event.validationDatasetVersion
        validationDatasetDigest = event.validationDatasetDigest
        evaluatedSampleCount = event.evaluatedSampleCount
        evaluationTaskType = event.evaluationTaskType
        evaluationMetrics = event.evaluationMetrics
        truePositiveCount = event.truePositiveCount
        trueNegativeCount = event.trueNegativeCount
        falsePositiveCount = event.falsePositiveCount
        falseNegativeCount = event.falseNegativeCount
    }

    @EventSourcingHandler
    fun evolve(event: GlobalModelEvaluationFailedEvent): TrainingRoundState = apply {
        trainingJobId = event.trainingJobId
        roundId = event.roundId
        evaluationFailures = event.evaluationFailures
        evaluationRetryAllowed = event.evaluationRetryAllowed
        failureReason = event.failureReason
    }

    @EventSourcingHandler
    fun evolve(event: GlobalModelEvaluationRetryRequestedEvent): TrainingRoundState = apply {
        trainingJobId = event.trainingJobId
        roundId = event.roundId
        evaluationRetryAllowed = event.evaluationRetryAllowed
        trainingRunConfigurationId = event.trainingRunConfigurationId
        trainingJobObjective = event.trainingJobObjective
        featureSchemaId = event.featureSchemaId
        roundNumber = event.roundNumber
        maxRounds = event.maxRounds
        minimumAccuracy = event.minimumAccuracy
        aggregatedModelId = event.aggregatedModelId
        modelPlugin = event.modelPlugin
        aggregatedModelArtifactUri = event.aggregatedModelArtifactUri
        aggregatedModelRegistryRef = event.aggregatedModelRegistryRef
        modelFormat = event.modelFormat
        modelArtifactDigest = event.modelArtifactDigest
        aggregatedModelSignatureUri = event.aggregatedModelSignatureUri
    }

    @EventSourcingHandler
    fun evolve(event: TrainingRoundCompletedEvent): TrainingRoundState = apply {
        currentState = TrainingRoundStateEnum.Completed
        trainingJobId = event.trainingJobId
        federationId = event.federationId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        trainingJobObjective = event.trainingJobObjective
        featureSchemaId = event.featureSchemaId
        roundId = event.roundId
        nextRoundId = event.nextRoundId
        roundNumber = event.roundNumber
        maxRounds = event.maxRounds
        minimumAccuracy = event.minimumAccuracy
        aggregatedModelId = event.aggregatedModelId
        modelPlugin = event.modelPlugin
        aggregatedModelArtifactUri = event.aggregatedModelArtifactUri
        aggregatedModelRegistryRef = event.aggregatedModelRegistryRef
        modelFormat = event.modelFormat
        modelArtifactDigest = event.modelArtifactDigest
        aggregatedModelSignatureUri = event.aggregatedModelSignatureUri
        globalAccuracy = event.globalAccuracy
        trainingStopped = event.trainingStopped
        stopReason = event.stopReason
        selectionMetric = event.selectionMetric
        bestScore = event.bestScore
        bestIteration = event.bestIteration
        bestEvaluationId = event.bestEvaluationId
        bestModelId = event.bestModelId
        bestCheckpointDigest = event.bestCheckpointDigest
        bestAccuracy = event.bestAccuracy
    }

    @EventSourcingHandler
    fun evolve(event: TrainingRoundFailedEvent): TrainingRoundState = apply {
        currentState = TrainingRoundStateEnum.Failed
        trainingJobId = event.trainingJobId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        featureSchemaId = event.featureSchemaId
        roundId = event.roundId
        selectedRuntimeCount = event.selectedRuntimeCount
        minimumNodesPerRound = event.minimumNodesPerRound
        failureReason = event.failureReason
    }

    @EventSourcingHandler
    fun evolve(event: HistoricalTrainingRoundRecoveredEvent): TrainingRoundState = apply {
        roundId = event.roundId
        trainingJobId = event.trainingJobId
        recoveryDigest = event.recoveryDigest
        canonicalRoundId = event.canonicalRoundId
        recoverySubmissionIds = event.recoverySubmissionIds
        federationId = event.federationId
        trainingRunConfigurationId = event.trainingRunConfigurationId
        featureSchemaId = event.featureSchemaId
        trainingJobObjective = event.trainingJobObjective
        roundNumber = event.roundNumber
        maxRounds = event.maxRounds
        minimumAccuracy = event.minimumAccuracy
        aggregationAlgorithm = event.aggregationAlgorithm
        minimumNodesPerRound = event.minimumNodesPerRound
        secureAggregationRequired = event.secureAggregationRequired
        selectedParticipants = event.selectedParticipants
        selectedOrganizationIds = event.selectedOrganizationIds
        selectedRuntimeIds = event.selectedRuntimeIds
        selectedOrganizationCount = event.selectedOrganizationCount
        selectedRuntimeCount = event.selectedRuntimeCount
    }
}
