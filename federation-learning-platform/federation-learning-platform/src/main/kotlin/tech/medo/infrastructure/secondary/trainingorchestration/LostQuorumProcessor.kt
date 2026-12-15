package tech.medo.infrastructure.secondary.trainingorchestration

import org.axonframework.messaging.commandhandling.gateway.CommandGateway
import org.slf4j.LoggerFactory
import org.springframework.data.domain.PageRequest
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import tech.jhipster.service.filter.StringFilter
import tech.medo.trainingorchestration.failtraininground.FailTrainingRoundCommand
import tech.medo.trainingorchestration.trainingroundprogress.*

@Component
class LostQuorumProcessor(
    private val rounds: TrainingRoundProgressReadModelRepository,
    private val gateway: CommandGateway,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    // Only committed projections trigger commands. A failed dispatch remains eligible on the next pass.
    @Scheduled(fixedDelayString = "\${training-orchestration.quorum-check-ms:10000}")
    fun checkRounds() {
        val criteria = TrainingRoundProgressReadModelCriteria().apply {
            currentPhase = StringFilter().apply { equals = "Running" }
            quorumStatus = StringFilter().apply { equals = "Lost" }
        }
        for (row in rounds.findAllByCriteria(criteria, PageRequest.of(0, 100)).content) {
            try {
                val command = FailTrainingRoundCommand(
                    checkNotNull(row.trainingJobId), checkNotNull(row.trainingRunConfigurationId),
                    checkNotNull(row.featureSchemaId), checkNotNull(row.roundId),
                    checkNotNull(row.selectedRuntimeCount), checkNotNull(row.minimumNodesPerRound),
                    checkNotNull(row.blockedReason),
                )
                gateway.send(command).resultMessage.join()
            } catch (e: Exception) {
                log.warn("Failed to close round {} after loss of quorum", row.roundId, e)
            }
        }
    }
}
