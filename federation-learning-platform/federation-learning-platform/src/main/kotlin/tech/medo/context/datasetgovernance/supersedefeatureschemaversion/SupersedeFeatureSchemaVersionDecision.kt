package tech.medo.datasetgovernance.supersedefeatureschemaversion

import tech.medo.datasetgovernance.supersedefeatureschemaversion.SupersedeFeatureSchemaVersionCommand


import tech.medo.datasetgovernance.events.FeatureSchemaVersionSupersededEvent
import tech.medo.datasetgovernance.featureschema.FeatureSchemaState


import tech.medo.datasetgovernance.domain.states.FeatureSchemaStateEnum


interface SupersedeFeatureSchemaVersionDecision {
    fun decide(command: SupersedeFeatureSchemaVersionCommand, state: FeatureSchemaState): List<Any> {
        if (state.currentState != FeatureSchemaStateEnum.Published) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "COMMAND_REQUIRES_STATE",
                i18nKey = "errors.datasetgovernance.supersedeFeatureSchemaVersion.requiresState",
                args = mapOf(
                    "command" to "SupersedeFeatureSchemaVersion",
                    "aggregate" to "FeatureSchema",
                    "expectedState" to "Published",
                    "actualState" to state.currentState.toString()
                ),
                message = "SupersedeFeatureSchemaVersion requires FeatureSchema to be Published."
            )
        }
        return listOf(
            FeatureSchemaVersionSupersededEvent(featureSchemaId = command.featureSchemaId, supersededByFeatureSchemaId = command.supersededByFeatureSchemaId, featureDomain = command.featureDomain, supersededVersion = "" /* TODO: derive value */, supersessionReason = command.supersessionReason, version = command.version)
        )
    }
}
