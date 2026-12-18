package tech.medo.infrastructure.secondary.modelrepository.modelartifact

import com.fasterxml.jackson.databind.ObjectMapper
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Version
import java.util.UUID
import org.axonframework.messaging.eventhandling.EventMessage
import org.springframework.context.annotation.Primary
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.modelrepository.events.FederatedModelArtifactRegisteredEvent
import tech.medo.modelrepository.events.ModelArtifactRegisteredEvent
import tech.medo.modelrepository.modelartifactcatalog.DefaultModelArtifactCatalogReadModelProjectionUpdater
import tech.medo.modelrepository.modelartifactcatalog.ModelArtifactCatalogReadModelRepository
import tech.medo.trainingorchestration.events.GlobalModelEvaluationSubmittedEvent
import tech.medo.trainingorchestration.events.TrainingJobCompletedEvent

// Registration and evaluation can run on different Axon segments. A versioned
// rendezvous row makes concurrent arrivals retry instead of losing an update.
@Entity
class ArtifactMetadataInbox(
    @Id val modelId: UUID,
    val jobId: UUID,
    val roundId: UUID,
    val digest: String
) {
    @Version var version: Long? = null
    var lastMessage: String? = null
    var selected: Boolean = false
    @Column(columnDefinition = "text")
    var pendingEvaluation: String? = null
    var testDueAt: java.time.Instant? = null
    var testAttempts: Int? = null
    var testStatus: String? = null
    @Column(columnDefinition = "text")
    var testReport: String? = null
}

interface ArtifactMetadataInboxes : JpaRepository<ArtifactMetadataInbox, UUID> {
    fun findFirstByTestDueAtLessThanEqualOrderByTestDueAtAsc(now: java.time.Instant): ArtifactMetadataInbox?
}

@Primary
@Component
@Transactional
class ArtifactMetadataUpdater(
    private val rows: ModelArtifactCatalogReadModelRepository,
    private val inboxes: ArtifactMetadataInboxes,
    private val mapper: ObjectMapper
) : DefaultModelArtifactCatalogReadModelProjectionUpdater(rows) {
    override fun update(event: ModelArtifactRegisteredEvent, message: EventMessage) {
        super.update(event, message)
        val row = checkNotNull(rows.findProjectionById(event.modelId))
        row.baseGlobalModelId = null
        rows.save(row)
    }

    override fun update(event: FederatedModelArtifactRegisteredEvent, message: EventMessage) {
        val inbox = inbox(event.modelId, event.trainingJobId, event.roundId, event.modelArtifactDigest)
        super.update(event, message)
        merge(inbox, message)
    }

    override fun update(event: GlobalModelEvaluationSubmittedEvent, message: EventMessage) {
        val inbox = inbox(event.aggregatedModelId, event.trainingJobId, event.roundId, event.modelArtifactDigest)
        inbox.pendingEvaluation = mapper.writeValueAsString(event)
        merge(inbox, message)
    }

    override fun update(event: TrainingJobCompletedEvent, message: EventMessage) {
        val inbox = inbox(event.finalModelId, event.trainingJobId, event.finalEvaluationReportId, event.finalModelArtifactDigest)
        inbox.selected = true
        merge(inbox, message)
    }

    private fun inbox(id: UUID, job: UUID, round: UUID, digest: String): ArtifactMetadataInbox {
        val entry = inboxes.findById(id).orElseGet { ArtifactMetadataInbox(id, job, round, digest) }
        require(entry.jobId == job && entry.roundId == round && entry.digest == digest) {
            "Conflicting training provenance for model $id"
        }
        return entry
    }

    private fun merge(inbox: ArtifactMetadataInbox, message: EventMessage) {
        inbox.lastMessage = message.identifier()
        val row = rows.findProjectionById(inbox.modelId)
        if (row != null) {
            require(row.trainingJobId == inbox.jobId && row.roundId == inbox.roundId && row.modelArtifactDigest == inbox.digest)
            row.selectedForJob = inbox.selected
            if (row.modelScope.isNullOrBlank()) row.modelScope = "GLOBAL"
            inbox.pendingEvaluation?.let {
                val evaluation = mapper.readValue(it, GlobalModelEvaluationSubmittedEvent::class.java)
                row.globalAccuracy = evaluation.globalAccuracy
                row.evaluationTaskType = evaluation.evaluationTaskType
                row.evaluatedSampleCount = evaluation.evaluatedSampleCount
                row.validationDatasetVersion = evaluation.validationDatasetVersion
                row.validationDatasetDigest = evaluation.validationDatasetDigest
                row.evaluationSummary = mapper.writeValueAsString(mapOf(
                    "metrics" to evaluation.evaluationMetrics?.observations?.associate { metric -> metric.metricCode to metric.metricValue },
                    "globalFairnessScore" to evaluation.globalFairnessScore,
                    "truePositiveCount" to evaluation.truePositiveCount, "trueNegativeCount" to evaluation.trueNegativeCount,
                    "falsePositiveCount" to evaluation.falsePositiveCount, "falseNegativeCount" to evaluation.falseNegativeCount
                ))
                inbox.pendingEvaluation = null
            }
            // Evaluation must not replace registration ownership or tenant metadata.
            if (row.selectedForJob == true && row.modelScope == "GLOBAL" && row.validationDatasetDigest != null &&
                inbox.testReport == null && inbox.testDueAt == null &&
                row.trainingSnapshot?.let { mapper.readTree(it).path("evaluationConfig").hasNonNull("testDataset") } == true) {
                inbox.testDueAt = java.time.Instant.now()
            }
            if (inbox.testDueAt != null || inbox.testReport != null) row.attachTest(mapper, inbox)
            row.projectionUpdatedAt = java.time.LocalDateTime.ofInstant(message.timestamp(), java.time.ZoneOffset.UTC)
            rows.save(row)
        }
        inboxes.save(inbox)
    }
}
