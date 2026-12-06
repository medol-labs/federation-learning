package tech.medo.domain.datasetgovernance.definefeatureschema

import org.springframework.stereotype.Component
import tech.medo.datasetgovernance.definefeatureschema.DefineFeatureSchemaCommand
import tech.medo.datasetgovernance.events.FeatureSchemaDefinedEvent
import tech.medo.datasetgovernance.featureschema.FeatureSchemaFeatureDomainVersionReservationState
import tech.medo.datasetgovernance.definefeatureschema.DefineFeatureSchemaDecision

@Component
class DefineFeatureSchemaDecisionComponent : DefineFeatureSchemaDecision {
    override fun decide(
        command: DefineFeatureSchemaCommand,
        featureSchemaFeatureDomainVersionReservation: FeatureSchemaFeatureDomainVersionReservationState
    ): List<Any> = super.decide(command, featureSchemaFeatureDomainVersionReservation).map { event ->
        if (event is FeatureSchemaDefinedEvent) event.copy(featureCount = event.features.size) else event
    }
}
