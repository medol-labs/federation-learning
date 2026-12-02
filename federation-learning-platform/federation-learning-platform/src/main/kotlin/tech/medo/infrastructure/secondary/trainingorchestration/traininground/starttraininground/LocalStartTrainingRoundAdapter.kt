package tech.medo.infrastructure.secondary.trainingorchestration.traininground.starttraininground

import tech.medo.domain.trainingorchestration.hasParticipantAggregates

import tech.medo.infrastructure.secondary.secureaggregation.secureaggregationsession.completehomomorphicaggregationsession.AggregationRuntimeProperties
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import tech.medo.trainingorchestration.starttraininground.StartTrainingRoundInput
import tech.medo.trainingorchestration.starttraininground.StartTrainingRoundResult
import tech.medo.trainingorchestration.starttraininground.StartTrainingRoundService

@Component
class LocalStartTrainingRoundAdapter(private val aggregation: AggregationRuntimeProperties) : StartTrainingRoundService {
    private val log = LoggerFactory.getLogger(LocalStartTrainingRoundAdapter::class.java)

    override fun supports(input: StartTrainingRoundInput): Boolean = true

    override fun execute(input: StartTrainingRoundInput): StartTrainingRoundResult {
        if (input.selectedRuntimeCount < input.minimumNodesPerRound) {
            return StartTrainingRoundResult.Rejected(
                failureReason = "Selected runtime count ${input.selectedRuntimeCount} is below required quorum ${input.minimumNodesPerRound}."
            )
        }
        if (aggregation.usesEmbedded() && (input.selectedRuntimeCount != 1 || input.secureAggregationRequired || hasParticipantAggregates(input.aggregationAlgorithm))) {
            return StartTrainingRoundResult.Rejected(
                failureReason = "Embedded aggregation requires one plaintext participant. Configure runtime-engine aggregation."
            )
        }
        log.info(
            "Starting training round locally. trainingJobId={}, roundId={}, roundNumber={}, selectedRuntimeCount={}, minimumNodesPerRound={}",
            input.trainingJobId,
            input.roundId,
            input.roundNumber,
            input.selectedRuntimeCount,
            input.minimumNodesPerRound
        )
        return StartTrainingRoundResult.Succeeded()
    }
}
