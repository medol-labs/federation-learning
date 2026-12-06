package tech.medo.domain.datasetgovernance.markcurrentrecommendedfeatureschemaversion

import org.springframework.stereotype.Component
import tech.medo.datasetgovernance.domain.states.FeatureSchemaStateEnum
import tech.medo.datasetgovernance.featureschema.FeatureSchemaState
import tech.medo.datasetgovernance.markcurrentrecommendedfeatureschemaversion.MarkCurrentRecommendedFeatureSchemaVersionCommand
import tech.medo.shared.domain.CommandRejectedException
import tech.medo.datasetgovernance.markcurrentrecommendedfeatureschemaversion.MarkCurrentRecommendedFeatureSchemaVersionDecision

@Component
class MarkCurrentRecommendedFeatureSchemaVersionDecisionComponent : MarkCurrentRecommendedFeatureSchemaVersionDecision {
    override fun decide(command: MarkCurrentRecommendedFeatureSchemaVersionCommand, state: FeatureSchemaState): List<Any> {
        if (state.currentState != FeatureSchemaStateEnum.Published || state.featureSchemaId != command.featureSchemaId
            || state.featureDomain != command.featureDomain || state.version != command.version) {
            throw CommandRejectedException(
                code = "FEATURE_SCHEMA_NOT_PUBLISHED",
                i18nKey = "errors.datasetgovernance.markCurrentRecommendedFeatureSchemaVersion.notPublished",
                args = mapOf("featureSchemaId" to command.featureSchemaId.toString()),
                message = "Choose a published feature schema to recommend."
            )
        }
        return super.decide(command, state)
    }
}
