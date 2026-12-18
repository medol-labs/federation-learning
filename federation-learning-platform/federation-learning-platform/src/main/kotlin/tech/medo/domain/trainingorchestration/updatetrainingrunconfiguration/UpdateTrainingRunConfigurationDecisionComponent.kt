package tech.medo.domain.trainingorchestration.updatetrainingrunconfiguration

import tech.medo.domain.trainingorchestration.validatePluginCombination
import tech.medo.domain.trainingorchestration.validateTrainingOptions
import tech.medo.domain.trainingorchestration.validatedEvaluationConfig
import tech.medo.domain.trainingorchestration.stoppingPolicy
import org.springframework.stereotype.Component
import tech.medo.modelrepository.modelartifactcatalog.ModelArtifactCatalogReadModelRepository
import tech.medo.trainingorchestration.domain.states.TrainingRunConfigurationStateEnum
import tech.medo.trainingorchestration.events.TrainingRunConfigurationUpdatedEvent
import tech.medo.trainingorchestration.trainingrunconfiguration.TrainingRunConfigurationState
import tech.medo.trainingorchestration.updatetrainingrunconfiguration.UpdateTrainingRunConfigurationCommand
import tech.medo.trainingorchestration.updatetrainingrunconfiguration.UpdateTrainingRunConfigurationDecision

@Component
class UpdateTrainingRunConfigurationDecisionComponent(
    private val modelArtifactCatalog: ModelArtifactCatalogReadModelRepository,
    private val inputConfigs: tech.medo.domain.trainingorchestration.ModelInputConfigs,
    @org.springframework.beans.factory.annotation.Value("\${secure-aggregation.paillier-enabled:false}")
    private val paillierEnabled: Boolean = false,
) : UpdateTrainingRunConfigurationDecision {
    override fun decide(command: UpdateTrainingRunConfigurationCommand, state: TrainingRunConfigurationState): List<Any> {
        require(state.currentState == TrainingRunConfigurationStateEnum.Draft) {
            "UpdateTrainingRunConfiguration requires TrainingRunConfiguration to be Draft."
        }
        val model = modelArtifactCatalog.findProjectionById(command.initialModelId)
            ?: error("Initial model ${command.initialModelId} is required to update a training run configuration.")

        tech.medo.domain.trainingorchestration.validateRuntimeProfile(model.modelPlugin, command.runtimeEnginePluginProfile)
        validateTrainingOptions(model.modelPlugin, command.optimizer, command.lossFunction)
        val policy = stoppingPolicy(command.selectionMetric, command.targetScore, command.patienceRounds,
            command.minimumAccuracy, command.maxRounds, command.modelInputConfig)
        tech.medo.domain.trainingorchestration.validateTrainingParameters(
            command.localEpochs, command.batchSize, command.learningRate, command.gradientClippingNorm,
        )
        validatePluginCombination(command.aggregationAlgorithm, model.modelFormat,
            command.secureAggregationRequired, command.personalizationMode, model.modelPlugin, paillierEnabled)
        require(!command.secureAggregationRequired || command.minimumNodesPerRound >= 2) { "Paillier requires at least two participants." }
        return listOf(
            TrainingRunConfigurationUpdatedEvent(
                trainingRunConfigurationId = command.trainingRunConfigurationId,
                configurationName = command.configurationName,
                federationId = command.federationId,
                federationName = command.federationName,
                featureSchemaId = command.featureSchemaId,
                featureDomain = command.featureDomain,
                featureSchemaVersion = command.featureSchemaVersion,
                initialModelId = command.initialModelId,
                initialModelName = model.modelName.orEmpty(),
                initialModelPlugin = model.modelPlugin,
                initialModelVersion = model.modelVersion.orEmpty(),
                initialModelArtifactUri = model.modelArtifactUri.orEmpty(),
                initialModelRegistryRef = model.modelRegistryRef?.takeIf { it.isNotBlank() } ?: model.modelName.orEmpty(),
                initialModelFormat = model.modelFormat.orEmpty(),
                initialModelArtifactDigest = model.modelArtifactDigest.orEmpty(),
                initialModelSignatureUri = model.modelSignatureUri,
                runtimeEngineProfileId = command.runtimeEngineProfileId,
                runtimeEngineProfileName = command.runtimeEngineProfileName,
                runtimeEnginePluginProfile = command.runtimeEnginePluginProfile,
                runtimeEngineImage = command.runtimeEngineImage,
                runtimeEngineImageDigest = command.runtimeEngineImageDigest,
                strategyName = command.strategyName,
                aggregationAlgorithm = command.aggregationAlgorithm,
                personalizationMode = command.personalizationMode ?: "GLOBAL_ONLY",
                personalizationScope = command.personalizationScope ?: "FEDERATION",
                personalizedArtifactPolicy = command.personalizedArtifactPolicy ?: "NONE",
                personalizationMetric = command.personalizationMetric,
                minimumPersonalizationLift = command.minimumPersonalizationLift,
                maxRounds = command.maxRounds,
                minimumNodesPerRound = command.minimumNodesPerRound,
                roundTimeoutSeconds = command.roundTimeoutSeconds,
                nodeResponseTimeoutSeconds = command.nodeResponseTimeoutSeconds,
                localEpochs = command.localEpochs,
                batchSize = command.batchSize,
                learningRate = command.learningRate,
                optimizer = command.optimizer,
                lossFunction = command.lossFunction,
                modelInputConfig = inputConfigs.validate(command.modelInputConfig, model.modelPlugin, command.featureSchemaId, command.lossFunction),
                evaluationConfig = validatedEvaluationConfig(command.evaluationConfig, command.modelInputConfig),
                selectionMetric = policy.metric,
                targetScore = command.targetScore,
                patienceRounds = policy.patience,
                gradientClippingNorm = command.gradientClippingNorm,
                secureAggregationRequired = command.secureAggregationRequired,
                minimumAccuracy = command.minimumAccuracy,
                minimumFairnessScore = command.minimumFairnessScore,
                updateReason = command.updateReason,
            ),
        )
    }
}
