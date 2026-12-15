package tech.medo.infrastructure.secondary.organizationmanagement.organizationdirectory

import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.time.LocalDateTime
import java.util.UUID
import org.springframework.data.jpa.repository.JpaRepository
import tech.medo.datasetgovernance.events.RuntimeDatasetApprovalRecordedEvent

@Entity
@Table(name = "runtime_dataset_approval", uniqueConstraints = [
    UniqueConstraint(columnNames = ["organization_id", "dataset_id"]),
])
class DatasetApprovalSnapshot(
    @Id val id: UUID,
    val organizationId: UUID,
    val datasetId: UUID,
    val approvalStatus: String,
    val occurredAt: LocalDateTime,
    val sourceSequence: Long,
)

interface DatasetApprovals : JpaRepository<DatasetApprovalSnapshot, UUID> {
    fun countByOrganizationIdAndApprovalStatus(organizationId: UUID, approvalStatus: String): Int
}

internal fun DatasetApprovals.record(event: RuntimeDatasetApprovalRecordedEvent) {
    val id = UUID.nameUUIDFromBytes("${event.organizationId}:${event.datasetId}".toByteArray())
    val previous = findById(id).orElse(null)
    val sequence = event.sourceSequence.toLong()
    val time = event.sourceOccurredAt.withNano(event.sourceOccurredAt.nano / 1000 * 1000)
    if (previous != null && (previous.occurredAt > time ||
            previous.occurredAt == time && previous.sourceSequence >= sequence)) return
    save(DatasetApprovalSnapshot(id, event.organizationId, event.datasetId, event.approvalStatus, time, sequence))
}
