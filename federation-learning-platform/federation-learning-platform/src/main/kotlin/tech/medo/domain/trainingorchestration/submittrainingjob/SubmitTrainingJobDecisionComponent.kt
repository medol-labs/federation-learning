package tech.medo.domain.trainingorchestration.submittrainingjob

import org.springframework.stereotype.Component
import tech.medo.datasetgovernance.featureschemacatalog.FeatureSchemaCatalogReadModelRepository
import tech.medo.shared.domain.CommandRejectedException
import tech.medo.trainingorchestration.submittrainingjob.SubmitTrainingJobCommand
import tech.medo.trainingorchestration.trainingjob.TrainingJobState
import tech.medo.trainingorchestration.submittrainingjob.SubmitTrainingJobDecision

fun interface TrainingPreflight {
    fun verify(configurationId: java.util.UUID, schemaId: java.util.UUID, jobId: java.util.UUID)
}

@Component
class SubmitTrainingJobDecisionComponent(
    private val schemas: FeatureSchemaCatalogReadModelRepository,
    private val preflight: TrainingPreflight,
) : SubmitTrainingJobDecision {
    override fun decide(command: SubmitTrainingJobCommand, state: TrainingJobState): List<Any> {
        val events = super.decide(command, state)
        val schemaId = requireNotNull(state.featureSchemaId)
        if (schemas.findById(schemaId)?.schemaStatus != "Published") {
            throw CommandRejectedException(
                code = "FEATURE_SCHEMA_NOT_PUBLISHED",
                i18nKey = "errors.trainingorchestration.submitTrainingJob.featureSchemaNotPublished",
                args = mapOf("featureSchemaId" to schemaId.toString()),
                message = "Feature schema $schemaId must be Published before submitting a training job."
            )
        }
        preflight.verify(requireNotNull(state.trainingRunConfigurationId), schemaId, command.trainingJobId)
        return events
    }
}
