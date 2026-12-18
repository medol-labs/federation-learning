package tech.medo.domain.modelrepository

import com.fasterxml.jackson.databind.ObjectMapper
import java.util.UUID
import org.springframework.stereotype.Component
import tech.medo.trainingorchestration.trainingroundprogress.TrainingRoundProgressReadModelKey
import tech.medo.trainingorchestration.trainingroundprogress.TrainingRoundProgressReadModelRepository
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelRepository

data class TrainingSnapshot(val parent: UUID, val schemaVersion: String?, val inputs: String?, val json: String)

@Component
class ArtifactTrainingMetadata(
    private val configurations: TrainingRunConfigurationCatalogReadModelRepository,
    private val rounds: TrainingRoundProgressReadModelRepository,
    private val mapper: ObjectMapper
) {
    fun snapshot(job: UUID, round: UUID, number: Int, configId: UUID, schema: UUID, plugin: String): TrainingSnapshot {
        val config = checkNotNull(configurations.findProjectionById(configId)) { "Missing configuration $configId" }
        val progress = checkNotNull(rounds.findProjectionById(TrainingRoundProgressReadModelKey(job, round))) {
            "Round $round has not been projected"
        }
        check(progress.roundNumber == number && progress.trainingRunConfigurationId == configId &&
            config.featureSchemaId == schema && config.initialModelPlugin == plugin) {
            "Model does not match the training configuration for round $round"
        }
        val parent = checkNotNull(progress.baseModelId) { "Base checkpoint for round $round is not available" }
        // Whitelist reproducibility fields; never serialize the projection or participant paths.
        val metadata = with(config) {
            mapOf(
                "schemaVersion" to 1, "initialModelId" to initialModelId,
                "evaluationConfig" to evaluationConfig?.takeIf(String::isNotBlank)?.let { mapper.readTree(it) }
                    ?.takeIf { it.has("testDataset") },
                "initialModelVersion" to initialModelVersion, "initialModelArtifactDigest" to initialModelArtifactDigest,
                "runtimeEngineProfileId" to runtimeEngineProfileId, "runtimeEnginePluginProfile" to runtimeEnginePluginProfile,
                "runtimeEngineImage" to runtimeEngineImage, "runtimeEngineImageDigest" to runtimeEngineImageDigest,
                "aggregationAlgorithm" to aggregationAlgorithm, "secureAggregationRequired" to secureAggregationRequired,
                "localEpochs" to localEpochs, "batchSize" to batchSize, "learningRate" to learningRate,
                "optimizer" to optimizer, "lossFunction" to lossFunction, "gradientClippingNorm" to gradientClippingNorm,
                "maxRounds" to maxRounds, "selectionMetric" to selectionMetric, "targetScore" to targetScore,
                "minimumAccuracy" to minimumAccuracy, "patienceRounds" to patienceRounds,
                "personalizationMode" to personalizationMode
            )
        }
        return TrainingSnapshot(parent, config.featureSchemaVersion, config.modelInputConfig, mapper.writeValueAsString(metadata))
    }
}
