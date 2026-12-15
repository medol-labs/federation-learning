package tech.medo.domain.datasetgovernance.recordruntimedatasetapproval

import org.springframework.stereotype.Component
import tech.medo.datasetgovernance.recordruntimedatasetapproval.RecordRuntimeDatasetApprovalDecision

@Component
class RecordRuntimeDatasetApprovalDecisionComponent : RecordRuntimeDatasetApprovalDecision {
    override fun decide(command: tech.medo.datasetgovernance.recordruntimedatasetapproval.RecordRuntimeDatasetApprovalCommand): List<Any> {
        require((command.sourceSequence.toLongOrNull() ?: 0L) > 0)
        require(command.approvalStatus in setOf("Approved", "Rejected", "ApprovalRevoked"))
        return super.decide(command)
    }
}
