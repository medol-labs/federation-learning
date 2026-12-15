package tech.medo.infrastructure.secondary.trainingorchestration.traininground.selecttrainingroundparticipants

import java.util.UUID
import org.axonframework.messaging.eventhandling.EventMessage
import org.springframework.context.annotation.Primary
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.shared.application.metadata.ProjectionMetadata
import tech.medo.trainingorchestration.events.TrainingJobSubmittedEvent
import tech.medo.trainingorchestration.events.TrainingRoundParticipantSelectionFailedEvent
import tech.medo.trainingorchestration.events.TrainingRoundParticipantsSelectedEvent
import tech.medo.trainingorchestration.trainingparticipanteligibility.*
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelRepository

@Component
@Primary
@Transactional
class ParticipantEligibilityUpdater(
    private val jdbc: JdbcTemplate,
    private val query: TrainingRoundParticipantQuery,
    private val configurations: TrainingRunConfigurationCatalogReadModelRepository,
    private val repository: TrainingParticipantEligibilityReadModelRepository,
) : TrainingParticipantEligibilityReadModelProjectionUpdater {
    override fun update(event: TrainingJobSubmittedEvent, message: EventMessage) {
        val minimum = configurations.findProjectionById(event.trainingRunConfigurationId)?.minimumNodesPerRound
        refresh(
            event.trainingJobId, event.federationId, event.federationName, event.featureSchemaId, event.featureDomain,
            event.featureSchemaVersion, minimum, query.select(event.federationId, event.featureSchemaId).candidates, message,
        )
    }

    override fun update(event: TrainingRoundParticipantsSelectedEvent, message: EventMessage) {
        refresh(
            event.trainingJobId, event.federationId, event.federationName, event.featureSchemaId, event.featureDomain,
            event.featureSchemaVersion, event.minimumNodesPerRound,
            event.selectedParticipants.map { TrainingRoundCandidate(it.organizationId, it.runtimeId, it.datasetId) },
            message,
        )
    }

    override fun update(event: TrainingRoundParticipantSelectionFailedEvent, message: EventMessage) {
        refresh(
            event.trainingJobId, event.federationId, event.federationName, event.featureSchemaId, event.featureDomain,
            event.featureSchemaVersion, event.minimumNodesPerRound,
            event.selectedParticipants.map { TrainingRoundCandidate(it.organizationId, it.runtimeId, it.datasetId) },
            message, event.failureReason,
        )
    }

    private fun refresh(
        job: UUID, federation: UUID, name: String?, schema: UUID, domain: String?, version: String?,
        minimum: Int?, candidates: List<TrainingRoundCandidate>, message: EventMessage, failure: String? = null,
    ) {
        val selected = candidates.associateBy { it.organizationId to it.runtimeId }
        val rows = jdbc.query(
            """
            select m.organization_id, m.organization_name, m.membership_status, r.runtime_id, r.identity_status,
                   d.dataset_id, d.dataset_name, d.schema_compatible, d.label_compatible, d.quality_score, a.approval_status
            from federation_membership_directory m
            left join runtime_identity_catalog r on r.organization_id = m.organization_id
            left join runtime_dataset_metadata_catalog d on d.runtime_id = r.runtime_id
              and d.organization_id = m.organization_id and d.feature_schema_id = ?
            left join runtime_dataset_approval a on a.dataset_id = d.dataset_id and a.organization_id = m.organization_id
            where m.federation_id = ?
            order by coalesce(d.profiled_at, d.projection_updated_at) desc nulls last, d.runtime_dataset_binding_id
            """.trimIndent(),
            { rs, _ ->
                TrainingParticipantEligibilityReadModelProjection().apply {
                    organizationId = rs.getObject("organization_id", UUID::class.java)
                    organizationName = rs.getString("organization_name")
                    participantStatus = rs.getString("membership_status")
                    runtimeId = rs.getObject("runtime_id", UUID::class.java)
                    runtimeIdentityActive = rs.getString("identity_status").equals("active", true)
                    datasetId = rs.getObject("dataset_id", UUID::class.java)
                    datasetName = rs.getString("dataset_name")
                    datasetApprovedForTraining = rs.getString("approval_status")?.let { it == "Approved" }
                    schemaCompatible = rs.getObject("schema_compatible", Boolean::class.javaObjectType)
                    labelCompatible = rs.getObject("label_compatible", Boolean::class.javaObjectType)
                    qualityScore = rs.getBigDecimal("quality_score")
                }
            }, schema, federation,
        ).groupBy { it.organizationId to it.runtimeId }
        // A selection is a snapshot. A later membership change must not erase a selected runtime.
        val keys = (rows.keys + selected.keys).ifEmpty { setOf(null to null) }
        jdbc.update("delete from training_participant_eligibility where training_job_id = ?", job)
        for (key in keys) {
            val candidate = selected[key]
            val options = rows[key].orEmpty()
            val row = if (candidate == null) options.firstOrNull() else options.firstOrNull {
                it.datasetId == candidate.datasetId && it.schemaCompatible == true && it.labelCompatible == true
            }
            val projection = row ?: TrainingParticipantEligibilityReadModelProjection().apply {
                organizationId = key.first
                runtimeId = key.second
                datasetId = candidate?.datasetId
                organizationName = options.firstOrNull()?.organizationName
                participantStatus = options.firstOrNull()?.participantStatus
            }
            projection.apply {
                eligibilityId = UUID.nameUUIDFromBytes("$job:$organizationId:$runtimeId".toByteArray())
                trainingJobId = job
                federationId = federation
                federationName = name
                featureSchemaId = schema
                featureDomain = domain
                featureSchemaVersion = version
                eligibleRuntimeCount = selected.size
                minimumNodesPerRound = minimum
                selectionReady = failure == null && minimum != null && minimum > 0 && selected.size >= minimum
                eligible = candidate != null
                if (candidate != null) runtimeIdentityActive = true
                matchedDatasetMetadataReady = candidate != null || (schemaCompatible == true && labelCompatible == true)
                datasetReady = matchedDatasetMetadataReady == true && datasetApprovedForTraining == true
                readinessStatus = if (candidate != null) "Ready" else "Blocked"
                val reason = when {
                    candidate != null -> null
                    organizationId == null -> "No federation membership"
                    participantStatus?.lowercase() !in setOf("joined", "approved", "active") -> "Membership not active"
                    runtimeIdentityActive != true -> "No active runtime identity"
                    matchedDatasetMetadataReady != true -> "No compatible dataset"
                    datasetApprovedForTraining != true -> "Dataset training approval missing or revoked"
                    else -> failure ?: "Not selected"
                }
                eligibilityReason = reason
                ineligibleReasons = listOfNotNull(reason)
                warningReasons = listOfNotNull(failure)
                ProjectionMetadata.assign(this, message)
            }
            repository.save(projection)
        }
    }
}
