package tech.medo.infrastructure.secondary.trainingorchestration.traininground.selecttrainingroundparticipants

import java.util.UUID
import org.springframework.jdbc.core.ResultSetExtractor
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository

@Repository
class TrainingRoundParticipantQuery(private val jdbc: NamedParameterJdbcTemplate) {
    fun select(federationId: UUID, featureSchemaId: UUID): TrainingRoundParticipantSelection =
        requireNotNull(jdbc.query(
            selectionSql,
            mapOf("federationId" to federationId, "featureSchemaId" to featureSchemaId),
            ResultSetExtractor { rows ->
                check(rows.next()) { "Participant selection must return its counts even when no candidates match." }
                val joinedCount = rows.getLong("joined_count")
                val compatibleCount = rows.getLong("compatible_count")
                val activeCount = rows.getLong("active_count")
                val unmatchedCount = rows.getLong("unmatched_count")
                val selectedOrganizationCount = rows.getInt("selected_organization_count")
                val selectedRuntimeCount = rows.getInt("selected_runtime_count")
                val candidates = buildList {
                    do {
                        val runtimeId = rows.getObject("runtime_id", UUID::class.java)
                        if (runtimeId != null) {
                            add(TrainingRoundCandidate(
                                organizationId = rows.getObject("organization_id", UUID::class.java),
                                runtimeId = runtimeId,
                                datasetId = rows.getObject("dataset_id", UUID::class.java),
                            ))
                        }
                    } while (rows.next())
                }
                TrainingRoundParticipantSelection(
                    joinedCount, compatibleCount, activeCount, unmatchedCount,
                    selectedOrganizationCount, selectedRuntimeCount, candidates,
                )
            },
        ))

    private companion object {
        val selectionSql = """
            with joined_organizations as (
                select distinct organization_id
                from federation_membership_directory
                where federation_id = :federationId and organization_id is not null
                  and lower(membership_status) in ('joined', 'approved', 'active')
            ), compatible_metadata as (
                select metadata.organization_id, metadata.runtime_id, metadata.dataset_id,
                       metadata.runtime_dataset_binding_id,
                       coalesce(metadata.profiled_at, metadata.projection_updated_at) as report_time
                from runtime_dataset_metadata_catalog metadata
                join joined_organizations joined on joined.organization_id = metadata.organization_id
                join runtime_dataset_approval approval on approval.organization_id = metadata.organization_id
                  and approval.dataset_id = metadata.dataset_id and approval.approval_status = 'Approved'
                where metadata.feature_schema_id = :featureSchemaId
                  and metadata.runtime_id is not null and metadata.dataset_id is not null
                  and metadata.schema_compatible = true and metadata.label_compatible = true
            ), active_runtimes as (
                select runtime.runtime_id, runtime.organization_id
                from runtime_identity_catalog runtime
                where lower(runtime.identity_status) = 'active'
                  and exists (
                      select 1 from compatible_metadata metadata
                      where metadata.organization_id = runtime.organization_id
                  )
            ), ranked_candidates as (
                select metadata.*,
                       row_number() over (
                           partition by metadata.runtime_id
                           order by metadata.report_time desc nulls last, metadata.runtime_dataset_binding_id
                       ) as candidate_rank
                from compatible_metadata metadata
                join active_runtimes runtime on runtime.runtime_id = metadata.runtime_id
                                            and runtime.organization_id = metadata.organization_id
            ), selected_candidates as (
                select * from ranked_candidates where candidate_rank = 1
            ), counts as (
                select
                    (select count(*) from joined_organizations) as joined_count,
                    (select count(*) from compatible_metadata) as compatible_count,
                    (select count(*) from active_runtimes) as active_count,
                    (select count(distinct metadata.runtime_id) from compatible_metadata metadata
                     where not exists (
                         select 1 from active_runtimes runtime where runtime.runtime_id = metadata.runtime_id
                           and runtime.organization_id = metadata.organization_id
                     )) as unmatched_count,
                    (select count(distinct organization_id) from selected_candidates) as selected_organization_count,
                    (select count(*) from selected_candidates) as selected_runtime_count
            )
            select counts.*, candidate.organization_id, candidate.runtime_id, candidate.dataset_id
            from counts left join selected_candidates candidate on true
            order by candidate.report_time desc nulls last, candidate.runtime_dataset_binding_id
        """.trimIndent()
    }
}

data class TrainingRoundCandidate(val organizationId: UUID, val runtimeId: UUID, val datasetId: UUID)

// Approval and metadata are projected independently. Never merge snapshots or relax eligibility.
internal fun awaitParticipantProjection(
    minimum: Int,
    pause: (Long) -> Unit = Thread::sleep,
    read: () -> TrainingRoundParticipantSelection,
): TrainingRoundParticipantSelection {
    var snapshot = read()
    for (delay in longArrayOf(100, 200, 400, 800, 1600)) {
        if (snapshot.selectedRuntimeCount >= minimum) break
        pause(delay)
        snapshot = read()
    }
    return snapshot
}

data class TrainingRoundParticipantSelection(
    val joinedCount: Long,
    val compatibleCount: Long,
    val activeCount: Long,
    val unmatchedCount: Long,
    val selectedOrganizationCount: Int,
    val selectedRuntimeCount: Int,
    val candidates: List<TrainingRoundCandidate>,
)
