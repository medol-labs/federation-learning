package tech.medo.domain.datasetgovernance.supersedefeatureschemaversion

import org.springframework.stereotype.Component
import tech.medo.datasetgovernance.domain.states.FeatureSchemaStateEnum
import tech.medo.datasetgovernance.events.FeatureSchemaVersionSupersededEvent
import tech.medo.datasetgovernance.featureschemacatalog.FeatureSchemaCatalogReadModelRepository
import tech.medo.datasetgovernance.featureschema.FeatureSchemaState
import tech.medo.datasetgovernance.supersedefeatureschemaversion.SupersedeFeatureSchemaVersionCommand
import tech.medo.datasetgovernance.supersedefeatureschemaversion.SupersedeFeatureSchemaVersionDecision
import tech.medo.shared.domain.CommandRejectedException

@Component
class SupersedeFeatureSchemaVersionDecisionComponent(
    private val schemas: FeatureSchemaCatalogReadModelRepository
) : SupersedeFeatureSchemaVersionDecision {
    override fun decide(command: SupersedeFeatureSchemaVersionCommand, state: FeatureSchemaState): List<Any> {
        val version = state.version
        val target = schemas.findById(command.supersededByFeatureSchemaId)
        if (state.currentState != FeatureSchemaStateEnum.Published || state.featureSchemaId != command.featureSchemaId
            || state.featureDomain != command.featureDomain || version == null || version != command.version
            || target?.schemaStatus != "Published" || target.featureDomain != state.featureDomain
            || !isLaterVersion(target.version, version)) {
            throw CommandRejectedException(
                code = "INVALID_FEATURE_SCHEMA_SUCCESSOR",
                i18nKey = "errors.datasetgovernance.supersedeFeatureSchemaVersion.invalidSuccessor",
                args = mapOf("featureSchemaId" to command.featureSchemaId.toString()),
                message = "Choose a later published feature schema in the same domain."
            )
        }
        return listOf(FeatureSchemaVersionSupersededEvent(
            featureSchemaId = command.featureSchemaId,
            supersededByFeatureSchemaId = command.supersededByFeatureSchemaId,
            featureDomain = command.featureDomain,
            supersededVersion = version,
            supersessionReason = command.supersessionReason,
            version = version
        ))
    }

    private fun isLaterVersion(candidate: String?, previous: String): Boolean {
        fun parts(raw: String?): List<java.math.BigInteger>? {
            val value = raw?.removePrefix("v") ?: return null
            if (!Regex("[0-9]+(\\.[0-9]+)*").matches(value)) return null
            return value.split('.').map { it.toBigInteger() }
        }
        val next = parts(candidate) ?: return false
        val old = parts(previous) ?: return false
        for (index in 0 until maxOf(next.size, old.size)) {
            val diff = (next.getOrNull(index) ?: java.math.BigInteger.ZERO)
                .compareTo(old.getOrNull(index) ?: java.math.BigInteger.ZERO)
            if (diff != 0) return diff > 0
        }
        return false
    }
}
