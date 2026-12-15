package tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution

import java.util.UUID
import org.springframework.stereotype.Component
import tech.medo.runtimeagentoperations.datasetreadiness.DatasetReadinessReadModelRepository

fun interface DatasetApproval {
    fun granted(organization: UUID, dataset: UUID?): Boolean
}

@Component
class LocalDatasetApproval(private val rows: DatasetReadinessReadModelRepository) : DatasetApproval {
    override fun granted(organization: UUID, dataset: UUID?): Boolean {
        val row = dataset?.let(rows::findProjectionById) ?: return false
        return row.organizationId == organization && row.approvalStatus == "Approved"
    }
}
