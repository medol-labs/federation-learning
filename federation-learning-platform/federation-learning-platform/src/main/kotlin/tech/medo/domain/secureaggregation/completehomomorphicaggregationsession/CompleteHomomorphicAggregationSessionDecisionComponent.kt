package tech.medo.domain.secureaggregation.completehomomorphicaggregationsession

import org.springframework.stereotype.Component
import tech.medo.secureaggregation.completehomomorphicaggregationsession.CompleteHomomorphicAggregationSessionDecision
import tech.medo.secureaggregation.completehomomorphicaggregationsession.CompleteHomomorphicAggregationSessionCommand
import tech.medo.secureaggregation.completehomomorphicaggregationsession.CompleteHomomorphicAggregationSessionResult
import tech.medo.secureaggregation.secureaggregationsession.SecureAggregationSessionState
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelRepository

@Component
class CompleteHomomorphicAggregationSessionDecisionComponent(
    private val configurations: TrainingRunConfigurationCatalogReadModelRepository,
) : CompleteHomomorphicAggregationSessionDecision {
    override fun decide(
        command: CompleteHomomorphicAggregationSessionCommand,
        state: SecureAggregationSessionState,
        portResult: CompleteHomomorphicAggregationSessionResult,
        now: java.time.LocalDateTime,
    ): List<Any> {
        when (portResult) {
            is CompleteHomomorphicAggregationSessionResult.Unavailable -> throw IllegalStateException(portResult.failureReason)
            is CompleteHomomorphicAggregationSessionResult.Rejected -> {
                if (state.currentState == tech.medo.secureaggregation.domain.states.SecureAggregationSessionStateEnum.Failed &&
                    state.failureReason == portResult.failureReason) return emptyList()
                check(state.currentState != tech.medo.secureaggregation.domain.states.SecureAggregationSessionStateEnum.Completed)
                return super.decide(command, state, portResult, now)
            }
            is CompleteHomomorphicAggregationSessionResult.Succeeded -> Unit
        }
        val configuration = requireNotNull(configurations.findProjectionById(command.trainingRunConfigurationId)) {
            "Training configuration is required to identify the aggregated model plugin."
        }
        val plugin = requireNotNull(configuration.initialModelPlugin?.takeIf { it.isNotBlank() }) {
            "Training configuration must provide initialModelPlugin."
        }
        require(command.modelPlugin.isBlank() || command.modelPlugin == plugin) {
            "Aggregated model plugin must match the training configuration."
        }
        return super.decide(command.copy(modelPlugin = plugin), state, portResult, now)
    }
}
