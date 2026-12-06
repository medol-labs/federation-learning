package tech.medo.domain.trainingorchestration.submitmodelupdatesubmission

import org.springframework.stereotype.Component
import tech.medo.trainingorchestration.submitmodelupdatesubmission.SubmitModelUpdateSubmissionDecision
import tech.medo.trainingorchestration.submitmodelupdatesubmission.SubmitModelUpdateSubmissionCommand
import tech.medo.trainingorchestration.traininground.TrainingRoundState
import tech.medo.trainingorchestration.domain.types.ModelUpdateReceipt
import tech.medo.trainingorchestration.domain.types.RoundSubmissionLedger
import tech.medo.trainingorchestration.events.ModelUpdateSubmissionReceivedEvent
import java.math.BigDecimal

@Component
class SubmitModelUpdateSubmissionDecisionComponent(
    private val custody: tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.preparehomomorphicencryptioncontext.SessionCustodyClient? = null
) : SubmitModelUpdateSubmissionDecision {
    override fun decide(command: SubmitModelUpdateSubmissionCommand, state: TrainingRoundState): List<Any> {
        val expectedMode = state.personalizationMode ?: command.personalizationMode ?: "GLOBAL_ONLY"
        if (expectedMode != "GLOBAL_ONLY") {
            require(command.personalizationMode == expectedMode) { "Model update personalization mode does not match the training round." }
            require(command.personalizationMode == "LOCAL_ADAPTATION") { "Unsupported personalization mode." }
            require(command.personalizedArtifactAvailable) { "Personalized execution must report a completed personalized model artifact." }
            require(command.personalizationTargetType == "PARTICIPANT" && command.personalizationTargetId == command.runtimeId) {
                "Personalized result target must match the contributing runtime."
            }
            require(command.personalizedArtifactPolicy in setOf("REGISTER_RUNTIME_LOCAL", "KEEP_AT_RUNTIME")) { "Unsupported personalized artifact policy." }
            require(command.personalizedModelId != null && !command.personalizedModelArtifactRef.isNullOrBlank()) { "Personalized model identity and reference are required." }
            require(command.personalizedModelArtifactDigest?.matches(Regex("sha256:[a-fA-F0-9]{64}")) == true) { "Personalized model digest is required." }
            val accuracy = requireNotNull(command.personalizedAccuracy) { "Personalized evaluation is required." }
            val lift = requireNotNull(command.personalizationLift) { "Personalization lift is required." }
            require(accuracy >= BigDecimal.ZERO && accuracy <= BigDecimal.ONE) { "Personalized accuracy must be between zero and one." }
            require(command.minimumPersonalizationLift == null || lift >= command.minimumPersonalizationLift) { "Personalization lift is below the configured minimum." }
        } else {
            require(!command.personalizedArtifactAvailable) { "Global-only execution must not register a personalized artifact." }
        }
        val receipts = state.submissionLedger?.receipts.orEmpty()
        val receipt = ModelUpdateReceipt(command.roundExecutionId, command.runtimeId, command.updateArtifactId, command.artifactDigest)
        receipts.firstOrNull { it.roundExecutionId == command.roundExecutionId }?.let {
            require(it == receipt) { "Conflicting model update for execution ${command.roundExecutionId}." }
            return emptyList()
        }
        // Older Received events have no ledger; do not reopen accepted contributions on replay.
        if (command.runtimeId in state.acceptedRuntimeIds) {
            require(command.artifactRef in state.acceptedModelUpdateArtifactRefs) {
                "Runtime ${command.runtimeId} already contributed a different update to this round."
            }
            return emptyList()
        }
        require(command.secureAggregationRequired == (state.secureAggregationRequired == true)) { "Protection policy mismatch" }
        if (command.secureAggregationRequired) {
            require(command.updateProtectionType == "HOMOMORPHIC_ENCRYPTED")
            val session = requireNotNull(state.secureAggregationSessionId)
            require(command.secureAggregationSessionId == session)
            require(command.encryptionScheme == "PAILLIER" && command.encryptionScheme == state.encryptionScheme &&
                command.publicKeyVersion == state.publicKeyVersion && command.runtimeId in state.selectedRuntimeIds) {
                "Ciphertext submission does not match the selected participant and round key"
            }
            require(command.artifactRef == "custody://sessions/$session/updates/${command.runtimeId}") {
                "Expected this participant's immutable custody reference"
            }
            requireNotNull(custody).verify(session, command.roundId, command.runtimeId, command.artifactDigest)
        } else require(command.updateProtectionType == "PLAIN")
        val received = super.decide(command, state).single() as ModelUpdateSubmissionReceivedEvent
        return listOf(received.copy(submissionLedger = RoundSubmissionLedger(receipts + receipt)))
    }
}
