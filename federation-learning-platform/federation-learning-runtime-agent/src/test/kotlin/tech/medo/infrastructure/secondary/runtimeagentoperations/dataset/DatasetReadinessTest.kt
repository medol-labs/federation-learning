package tech.medo.infrastructure.secondary.runtimeagentoperations.dataset

import java.util.UUID
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import tech.medo.runtimeagentoperations.datasetreadiness.DatasetReadinessReadModelProjection

class DatasetReadinessTest {
    @Test
    fun staleSuccessFlagsCannotMaskFailureOrRevocation() {
        val row = DatasetReadinessReadModelProjection().apply {
            runtimeId = UUID.randomUUID()
            accessStatus = "Checked"
            readable = true
            schemaReadable = true
            sampleBatchReadable = true
            metadataStatus = "Reported"
            sampleCount = 12
            contractStatus = "ContractValidationCompleted"
            schemaCompatible = true
            labelCompatible = true
            approvalStatus = "Approved"
        }
        row.evaluateReadiness()
        assertEquals(100, row.readinessScore)
        assertEquals(true, row.readyForTraining)
        assertNull(row.canBeSelectedForTraining)
        row.approvalStatus = "ApprovalRevoked"
        row.accessStatus = "Failed"
        row.evaluateReadiness()
        assertEquals(50, row.readinessScore)
        assertEquals(false, row.readyForTraining)
        assertEquals(listOf("DatasetAccess", "TrainingApproval"), row.missingRequirements)
    }
}
