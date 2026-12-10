package tech.medo.datasetgovernance.markcurrentrecommendedfeatureschemaversion

import tech.medo.datasetgovernance.markcurrentrecommendedfeatureschemaversion.MarkCurrentRecommendedFeatureSchemaVersionCommand


import tech.medo.datasetgovernance.events.CurrentRecommendedFeatureSchemaVersionMarkedEvent
import tech.medo.datasetgovernance.featureschema.FeatureSchemaState


import tech.medo.datasetgovernance.domain.states.FeatureSchemaStateEnum


interface MarkCurrentRecommendedFeatureSchemaVersionDecision {
    fun decide(command: MarkCurrentRecommendedFeatureSchemaVersionCommand, state: FeatureSchemaState): List<Any> {
        if (state.currentState != FeatureSchemaStateEnum.Published) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.datasetgovernance.markCurrentRecommendedFeatureSchemaVersion.requiresState",
                args = mapOf(
                    "command" to "MarkCurrentRecommendedFeatureSchemaVersion",
                    "aggregate" to "FeatureSchema",
                    "expectedState" to "Published",
                    "actualState" to state.currentState.toString()
                ),
                message = "MarkCurrentRecommendedFeatureSchemaVersion requires FeatureSchema to be Published."
            )
        }
        return listOf(
            CurrentRecommendedFeatureSchemaVersionMarkedEvent(featureSchemaId = command.featureSchemaId, featureDomain = command.featureDomain, recommendedVersion = command.version, recommendationNote = command.recommendationNote, version = command.version)
        )
    }
}
