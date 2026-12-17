package tech.medo.infrastructure.secondary.trainingorchestration

import java.util.UUID
import org.axonframework.messaging.eventhandling.EventMessage
import org.springframework.context.annotation.Primary
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.infrastructure.secondary.federationmanagement.FederationCounts
import tech.medo.trainingorchestration.domain.states.TrainingJobStateEnum
import tech.medo.trainingorchestration.events.*
import tech.medo.trainingorchestration.trainingjobdashboard.*
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelRepository

@Component
@Primary
@Transactional
class TrainingDashboardUpdater(
    private val refs: tech.medo.infrastructure.secondary.references.ProjectionReferences,
    private val rows: TrainingJobDashboardReadModelRepository,
    private val configurations: TrainingRunConfigurationCatalogReadModelRepository,
    private val counts: FederationCounts,
    private val starts: DashboardStarts,
) : DefaultTrainingJobDashboardReadModelProjectionUpdater(rows) {
    override fun update(event: tech.medo.datasetgovernance.events.FeatureSchemaDefinedEvent, message: EventMessage) {
        refs.fill("training_job_dashboard", "feature_schema_id", event.featureSchemaId, "feature_domain", event.featureDomain)
        refs.fill("training_job_dashboard", "feature_schema_id", event.featureSchemaId, "feature_schema_version", event.version)
    }

    override fun update(event: tech.medo.federationmanagement.events.FederationCreatedEvent, message: EventMessage) {
        refs.fill("training_job_dashboard", "federation_id", event.federationId, "federation_name", event.federationName)
    }

    override fun update(event: TrainingJobCreatedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId)
    }

    override fun update(event: TrainingJobSubmittedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId)
    }

    override fun update(event: TrainingJobPausedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId) { blockedReason = event.pauseReason }
    }

    override fun update(event: TrainingJobResumedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId) { blockedReason = null }
    }

    override fun update(event: TrainingJobCanceledEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId) { stopReason = event.cancelReason }
    }

    override fun update(event: TrainingJobQualityRejectedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId)
    }

    override fun update(event: TrainingJobCompletedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId) {
            globalAccuracy = event.finalGlobalAccuracy
            roundProgressPercent = 100
        }
    }

    override fun update(event: TrainingRoundStartedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId) {
            if (state == TrainingJobStateEnum.Submitted) state = TrainingJobStateEnum.Running
            startedRuntimeCount = starts.countByRoundId(event.roundId).takeIf { it > 0 }
        }
    }

    override fun update(event: ParticipantExecutionStatusRecordedEvent, message: EventMessage) {
        if (event.executionStatus !in startedStatuses) return
        if (rows.findProjectionById(event.trainingJobId)?.currentRoundNumber != event.roundNumber) return
        starts.save(DashboardStart(factId(event.roundId, "started", event.runtimeId), event.roundId))
        refresh(event.trainingJobId) {
            if (currentRoundNumber == event.roundNumber) startedRuntimeCount = starts.countByRoundId(event.roundId)
        }
    }

    override fun update(event: TrainingRoundCompletedEvent, message: EventMessage) {
        super.update(event, message)
        refresh(event.trainingJobId) {
            roundProgressPercent = if (event.trainingStopped) 100 else progress(event.roundNumber, event.maxRounds)
            stopReason = event.stopReason.takeIf { event.trainingStopped }
        }
    }

    private fun progress(completed: Int, total: Int) =
        if (total > 0) (100L * completed / total).toInt().coerceIn(0, 100) else null

    private fun refresh(job: UUID, change: TrainingJobDashboardReadModelProjection.() -> Unit = {}) {
        val row = checkNotNull(rows.findProjectionById(job))
        row.change()
        if (row.featureDomain.isNullOrBlank() || row.featureSchemaVersion.isNullOrBlank()) {
            refs.schema(row.featureSchemaId)?.let {
                if (row.featureDomain.isNullOrBlank()) row.featureDomain = it["feature_domain"] as? String
                if (row.featureSchemaVersion.isNullOrBlank()) row.featureSchemaVersion = it["version"] as? String
            }
        }
        if (row.federationName.isNullOrBlank()) row.federationName = refs.federation(row.federationId)?.get("federation_name") as? String
        with(row) {
            trainingRunConfigurationId?.let(configurations::findProjectionById)?.let { config ->
                strategyName = strategyName ?: config.strategyName
                aggregationAlgorithm = aggregationAlgorithm ?: config.aggregationAlgorithm
                featureDomain = featureDomain ?: config.featureDomain
                featureSchemaVersion = featureSchemaVersion ?: config.featureSchemaVersion
                federationName = federationName ?: config.federationName
                minimumNodesPerRound = minimumNodesPerRound ?: config.minimumNodesPerRound
                maxRounds = maxRounds ?: config.maxRounds
                secureAggregationRequired = secureAggregationRequired ?: config.secureAggregationRequired
            }
            workflowStage = state?.name
            workflowStep = when (state) {
                TrainingJobStateEnum.Draft -> 1
                TrainingJobStateEnum.Submitted -> 2
                TrainingJobStateEnum.Running, TrainingJobStateEnum.Paused -> 3
                TrainingJobStateEnum.Canceled, TrainingJobStateEnum.Completed, TrainingJobStateEnum.Failed -> 4
                else -> null
            }
            canSubmit = state == TrainingJobStateEnum.Draft
            canStartRound = state == TrainingJobStateEnum.Submitted
            canPause = state == TrainingJobStateEnum.Running
            canResume = state == TrainingJobStateEnum.Paused
            canCancel = canPause
            canComplete = canPause == true && roundProgressPercent == 100
            availableActions = buildList {
                if (canSubmit == true) add("SubmitTrainingJob")
                if (canPause == true) add("PauseTrainingJob")
                if (canResume == true) add("ResumeTrainingJob")
                if (canCancel == true) add("CancelTrainingJob")
            }
            nextAction = when (state) {
                TrainingJobStateEnum.Draft -> "SubmitTrainingJob"
                TrainingJobStateEnum.Submitted -> "SelectTrainingRoundParticipants"
                TrainingJobStateEnum.Paused -> "ResumeTrainingJob"
                TrainingJobStateEnum.Running -> if (canComplete == true) "CompleteTrainingJob" else "MonitorTrainingRound"
                else -> null
            }
            if (state == TrainingJobStateEnum.Completed) roundProgressPercent = 100
            if (roundProgressPercent == null) roundProgressPercent = 0
        }
        rows.save(row)
        row.federationId?.let(counts::refresh)
    }
}
