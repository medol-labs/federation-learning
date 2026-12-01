package tech.medo.infrastructure.secondary.trainingorchestration.traininground.aggregateplainmodelupdates

import java.util.UUID
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository

data class ParticipantAggregate(val fileId: UUID, val uri: String, val digest: String)

@Repository
class ParticipantAggregateStore(private val jdbc: JdbcTemplate) {
    fun record(modelId: UUID, runtimeId: UUID, artifact: ParticipantAggregate) {
        jdbc.update(
            """insert into fl_participant_aggregate (model_id, runtime_id, file_id, artifact_uri, digest)
               values (?, ?, ?, ?, ?) on conflict do nothing""",
            modelId, runtimeId, artifact.fileId, artifact.uri, artifact.digest
        )
        check(find(modelId, runtimeId) == artifact) { "Participant aggregate changed on retry." }
    }

    fun find(modelId: UUID, runtimeId: UUID): ParticipantAggregate? =
        jdbc.query(
            "select file_id, artifact_uri, digest from fl_participant_aggregate where model_id = ? and runtime_id = ?",
            { row, _ -> ParticipantAggregate(row.getObject(1, UUID::class.java), row.getString(2), row.getString(3)) },
            modelId, runtimeId
        ).singleOrNull()
}
