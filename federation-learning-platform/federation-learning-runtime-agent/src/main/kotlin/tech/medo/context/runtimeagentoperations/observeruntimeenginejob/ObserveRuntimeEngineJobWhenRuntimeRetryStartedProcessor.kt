package tech.medo.runtimeagentoperations.observeruntimeenginejob

import tech.medo.runtimeagentoperations.events.RoundExecutionRuntimeRetryStartedEvent
import tech.medo.runtimeagentoperations.observeruntimeenginejob.ObserveRuntimeEngineJobCommand
import java.util.UUID;
import java.math.BigDecimal;
import org.axonframework.messaging.commandhandling.gateway.CommandGateway
import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.axonframework.messaging.core.annotation.Namespace
import org.springframework.stereotype.Component

@Namespace("automation-runtime-agent-operations-observe-runtime-engine-job")
@Component
class ObserveRuntimeEngineJobWhenRuntimeRetryStartedProcessor(private val commandGateway: CommandGateway) {
    @EventHandler
    fun on(event: RoundExecutionRuntimeRetryStartedEvent): java.util.concurrent.CompletableFuture<*> =
        commandGateway.send(ObserveRuntimeEngineJobCommand(roundExecutionId = event.roundExecutionId, executionSessionId = event.executionSessionId, executionPlanId = event.executionPlanId, trainingJobId = event.trainingJobId, trainingRunConfigurationId = event.trainingRunConfigurationId, roundId = event.roundId, roundNumber = event.roundNumber, runtimeId = event.runtimeId, organizationId = event.organizationId, featureSchemaId = event.featureSchemaId, personalizationMode = event.personalizationMode, personalizationScope = event.personalizationScope, personalizedArtifactPolicy = event.personalizedArtifactPolicy, personalizationMetric = event.personalizationMetric, minimumPersonalizationLift = event.minimumPersonalizationLift, personalizationTargetType = event.personalizationTargetType, personalizationTargetId = event.personalizationTargetId, personalizationCohortId = event.personalizationCohortId, personalizationProfileId = event.personalizationProfileId, runtimeEngineJobId = event.runtimeEngineJobId, secureAggregationRequired = event.secureAggregationRequired, secureAggregationSessionId = event.secureAggregationSessionId, encryptionScheme = event.encryptionScheme, publicKeyVersion = event.publicKeyVersion)).resultMessage
}
