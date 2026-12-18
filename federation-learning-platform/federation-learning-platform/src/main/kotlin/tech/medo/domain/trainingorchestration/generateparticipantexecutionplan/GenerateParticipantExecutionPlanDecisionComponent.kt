package tech.medo.domain.trainingorchestration.generateparticipantexecutionplan

import tech.medo.domain.trainingorchestration.hasParticipantAggregates

import org.slf4j.LoggerFactory
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Component
import tech.jhipster.service.filter.IntegerFilter
import tech.jhipster.service.filter.StringFilter
import tech.medo.modelrepository.modelartifactcatalog.ModelArtifactCatalogReadModelProjection
import tech.medo.modelrepository.modelartifactcatalog.ModelArtifactCatalogReadModelRepository
import tech.medo.trainingorchestration.events.ParticipantExecutionPlanGeneratedEvent
import tech.medo.trainingorchestration.generateparticipantexecutionplan.GenerateParticipantExecutionPlanCommand
import tech.medo.trainingorchestration.generateparticipantexecutionplan.GenerateParticipantExecutionPlanDecision
import tech.medo.modelrepository.personalizedmodelcatalog.PersonalizedModelCatalogReadModelCriteria
import tech.medo.modelrepository.personalizedmodelcatalog.PersonalizedModelCatalogReadModel
import tech.medo.modelrepository.personalizedmodelcatalog.PersonalizedModelCatalogReadModelRepository
import tech.medo.trainingorchestration.trainingroundprogress.TrainingRoundProgressReadModel
import tech.medo.trainingorchestration.trainingroundprogress.TrainingRoundProgressReadModelCriteria
import tech.medo.trainingorchestration.trainingroundprogress.TrainingRoundProgressReadModelRepository
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelProjection
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelRepository
import tech.medo.infrastructure.secondary.trainingorchestration.traininground.aggregateplainmodelupdates.ParticipantAggregateStore
import java.util.UUID

fun interface InitialWeights {
    fun prepare(command: GenerateParticipantExecutionPlanCommand, configuration: TrainingRunConfigurationCatalogReadModelProjection): Artifact

    data class Artifact(val artifactUri: String, val digest: String)
}

@Component
class GenerateParticipantExecutionPlanDecisionComponent(
    private val trainingRunConfigurationCatalog: TrainingRunConfigurationCatalogReadModelRepository,
    private val trainingRoundProgress: TrainingRoundProgressReadModelRepository,
    private val modelArtifactCatalog: ModelArtifactCatalogReadModelRepository,
    private val participantAggregates: ParticipantAggregateStore,
    private val personalizedModelCatalog: PersonalizedModelCatalogReadModelRepository,
    private val initialWeights: InitialWeights,
) : GenerateParticipantExecutionPlanDecision {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun decide(command: GenerateParticipantExecutionPlanCommand): List<Any> {
        val configuration = trainingRunConfigurationCatalog.findProjectionById(command.trainingRunConfigurationId)
            ?: error(
                "Training run configuration ${command.trainingRunConfigurationId} is required to generate participant execution plans.",
            )
        val baseModel = resolveBaseModel(command, configuration)
        val runtimeEngineProfile = resolveRuntimeEngineProfile(command, configuration)
        val personalizedBaseModel = if (hasParticipantAggregates(configuration.aggregationAlgorithm) && command.roundNumber > 1) {
            participantAggregates.find(baseModel.baseModelId, command.runtimeId)?.let {
                PersonalizedBaseModelSnapshot(it.fileId, it.uri, it.digest)
            }
        } else resolvePersonalizedBaseModel(command)
        log.info(
            "Generated participant execution plan. trainingJobId={}, roundId={}, roundNumber={}, runtimeId={}, baseModelId={}, personalizedBaseModelId={}, artifactUri={}",
            command.trainingJobId,
            command.roundId,
            command.roundNumber,
            command.runtimeId,
            baseModel.baseModelId,
            personalizedBaseModel?.personalizedBaseModelId,
            baseModel.baseModelArtifactUri,
        )

        return listOf(
            ParticipantExecutionPlanGeneratedEvent(
                executionPlanId = command.executionPlanId,
                executionSessionId = command.executionSessionId,
                trainingJobId = command.trainingJobId,
                federationId = command.federationId,
                federationName = command.federationName,
                trainingRunConfigurationId = command.trainingRunConfigurationId,
                configurationName = command.configurationName,
                trainingJobObjective = command.trainingJobObjective,
                featureSchemaId = command.featureSchemaId,
                roundId = command.roundId,
                roundNumber = command.roundNumber,
                runtimeId = command.runtimeId,
                datasetId = requireNotNull(command.datasetId) { "Execution plan requires the dataset selected for this runtime." },
                organizationId = command.organizationId,
                personalizationMode = command.personalizationMode,
                personalizationScope = command.personalizationScope,
                personalizedArtifactPolicy = command.personalizedArtifactPolicy,
                personalizationMetric = command.personalizationMetric,
                minimumPersonalizationLift = command.minimumPersonalizationLift,
                personalizationTargetType = command.personalizationTargetType,
                personalizationTargetId = command.personalizationTargetId,
                personalizationCohortId = command.personalizationCohortId,
                personalizationProfileId = command.personalizationProfileId,
                baseModelId = baseModel.baseModelId,
                baseModelArtifactUri = baseModel.baseModelArtifactUri,
                baseModelRegistryRef = baseModel.baseModelRegistryRef,
                baseModelPlugin = baseModel.baseModelPlugin,
                modelInputConfig = configuration.modelInputConfig,
                baseModelFormat = baseModel.baseModelFormat,
                baseModelArtifactDigest = baseModel.baseModelArtifactDigest,
                baseModelSignatureUri = baseModel.baseModelSignatureUri,
                personalizedBaseModelId = personalizedBaseModel?.personalizedBaseModelId,
                personalizedBaseModelArtifactUri = personalizedBaseModel?.personalizedBaseModelArtifactUri,
                personalizedBaseModelArtifactDigest = personalizedBaseModel?.personalizedBaseModelArtifactDigest,
                runtimeEngineProfileId = runtimeEngineProfile.runtimeEngineProfileId,
                runtimeEngineProfileName = runtimeEngineProfile.runtimeEngineProfileName,
                runtimeEnginePluginProfile = runtimeEngineProfile.runtimeEnginePluginProfile,
                runtimeEngineImage = runtimeEngineProfile.runtimeEngineImage,
                runtimeEngineImageDigest = runtimeEngineProfile.runtimeEngineImageDigest,
                secureAggregationRequired = command.secureAggregationRequired,
                secureAggregationSessionId = command.secureAggregationSessionId,
                encryptionScheme = command.encryptionScheme,
                publicKeyVersion = command.publicKeyVersion,
                publicKeyRef = command.publicKeyRef,
                encryptedParameterScale = command.encryptedParameterScale,
            ),
        )
    }

    private fun resolveBaseModel(
        command: GenerateParticipantExecutionPlanCommand,
        configuration: TrainingRunConfigurationCatalogReadModelProjection,
    ): BaseModelSnapshot {
        if (command.roundNumber > 1) {
            return checkNotNull(previousRoundSnapshot(command)) {
                "Training requires the completed aggregate from round ${command.roundNumber - 1}."
            }
        }

        val initial = BaseModelSnapshot(
            baseModelId = configuration.initialModelId
                ?: error("TrainingRunConfiguration ${command.trainingRunConfigurationId} does not provide initialModelId."),
            baseModelArtifactUri = configuration.initialModelArtifactUri
                ?: error("TrainingRunConfiguration ${command.trainingRunConfigurationId} does not provide initialModelArtifactUri."),
            baseModelRegistryRef = configuration.initialModelRegistryRef
                ?: error("TrainingRunConfiguration ${command.trainingRunConfigurationId} does not provide initialModelRegistryRef."),
            baseModelPlugin = configuration.initialModelPlugin
                ?: error(
                    "TrainingRunConfiguration ${command.trainingRunConfigurationId} does not provide initialModelPlugin.",
                ),
            baseModelFormat = configuration.initialModelFormat
                ?: error("TrainingRunConfiguration ${command.trainingRunConfigurationId} does not provide initialModelFormat."),
            baseModelArtifactDigest = configuration.initialModelArtifactDigest
                ?: error("TrainingRunConfiguration ${command.trainingRunConfigurationId} does not provide initialModelArtifactDigest."),
            baseModelSignatureUri = configuration.initialModelSignatureUri,
        )
        if (!initial.baseModelArtifactUri.startsWith("builtin://") &&
            !initial.baseModelArtifactUri.matches(Regex("file://[0-9a-fA-F-]{36}")) &&
            !initial.baseModelArtifactUri.matches(Regex("https?://[^/]+/api/files/[0-9a-fA-F-]{36}/content"))) return initial
        val weights = initialWeights.prepare(command, configuration)
        return initial.copy(
            baseModelArtifactUri = weights.artifactUri,
            baseModelArtifactDigest = weights.digest,
            baseModelSignatureUri = null,
        )
    }

    private fun resolveRuntimeEngineProfile(
        command: GenerateParticipantExecutionPlanCommand,
        configuration: TrainingRunConfigurationCatalogReadModelProjection,
    ): RuntimeEngineProfileSnapshot =
        RuntimeEngineProfileSnapshot(
            runtimeEngineProfileId = configuration.runtimeEngineProfileId
                ?: error("TrainingRunConfiguration ${command.trainingRunConfigurationId} does not provide runtimeEngineProfileId."),
            runtimeEngineProfileName = configuration.runtimeEngineProfileName,
            runtimeEnginePluginProfile = configuration.runtimeEnginePluginProfile
                ?: error("TrainingRunConfiguration ${command.trainingRunConfigurationId} does not provide runtimeEnginePluginProfile."),
            runtimeEngineImage = configuration.runtimeEngineImage
                ?: error("TrainingRunConfiguration ${command.trainingRunConfigurationId} does not provide runtimeEngineImage."),
            runtimeEngineImageDigest = configuration.runtimeEngineImageDigest,
        )

    private fun previousRoundSnapshot(command: GenerateParticipantExecutionPlanCommand): BaseModelSnapshot? {
        val criteria = TrainingRoundProgressReadModelCriteria().apply {
            trainingJobId = command.trainingJobId.asStringFilter()
            roundNumber = IntegerFilter().apply {
                equals = command.roundNumber - 1
            }
            aggregatedModelId = StringFilter().apply { specified = true }
        }
        val previousRound = trainingRoundProgress.findAllByCriteria(
            criteria, PageRequest.of(0, 1, Sort.by(Sort.Order.desc("roundNumber"), Sort.Order.asc("roundId"))),
        ).content.firstOrNull()

        return previousRound?.toBaseModelSnapshot()
    }

    private fun TrainingRoundProgressReadModel.toBaseModelSnapshot(): BaseModelSnapshot? {
        val modelId = aggregatedModelId ?: return null
        val model = modelArtifactCatalog.findProjectionById(modelId)
            ?: error("Aggregated model $modelId is required to generate the next round execution plan.")

        return model.toBaseModelSnapshot()
    }

    private fun ModelArtifactCatalogReadModelProjection.toBaseModelSnapshot(): BaseModelSnapshot =
        BaseModelSnapshot(
            baseModelId = modelId ?: error("ModelArtifactCatalog projection does not provide modelId."),
            baseModelArtifactUri = modelArtifactUri ?: error("ModelArtifactCatalog $modelId does not provide modelArtifactUri."),
            baseModelRegistryRef = modelRegistryRef ?: error("ModelArtifactCatalog $modelId does not provide modelRegistryRef."),
            baseModelPlugin = modelPlugin ?: error("ModelArtifactCatalog $modelId does not provide modelPlugin."),
            baseModelFormat = modelFormat ?: error("ModelArtifactCatalog $modelId does not provide modelFormat."),
            baseModelArtifactDigest = modelArtifactDigest ?: error("ModelArtifactCatalog $modelId does not provide modelArtifactDigest."),
            baseModelSignatureUri = modelSignatureUri,
        )

    private fun resolvePersonalizedBaseModel(command: GenerateParticipantExecutionPlanCommand): PersonalizedBaseModelSnapshot? {
        if (command.roundNumber <= 1 || command.personalizationMode.isNullOrBlank() || command.personalizationMode == "GLOBAL_ONLY") {
            return null
        }

        val criteria = PersonalizedModelCatalogReadModelCriteria().apply {
            trainingJobId = command.trainingJobId.asStringFilter()
            trainingRunConfigurationId = command.trainingRunConfigurationId.asStringFilter()
            runtimeId = command.runtimeId.asStringFilter()
            featureSchemaId = command.featureSchemaId.asStringFilter()
            personalizationTargetType = command.personalizationTargetType?.asStringFilter()
            personalizationTargetId = command.personalizationTargetId?.asStringFilter()
            personalizationCohortId = command.personalizationCohortId?.asStringFilter()
            personalizationProfileId = command.personalizationProfileId?.asStringFilter()
            roundNumber = IntegerFilter().apply { lessThan = command.roundNumber }
        }
        val pageable = PageRequest.of(
            0, 1, Sort.by(Sort.Order.desc("roundNumber"), Sort.Order.asc("personalizedModelId")),
        )

        val previous = personalizedModelCatalog.findAllByCriteria(criteria, pageable).content.firstOrNull()
        if (previous != null) {
            return previous.toPersonalizedBaseModelSnapshot()
        }

        // Older projections can lack a round number. Only use them if there is no matching numbered round.
        criteria.roundNumber = IntegerFilter().apply { specified = false }
        return personalizedModelCatalog.findAllByCriteria(criteria, pageable)
            .content.firstOrNull()?.toPersonalizedBaseModelSnapshot()
    }

    private fun PersonalizedModelCatalogReadModel.toPersonalizedBaseModelSnapshot(): PersonalizedBaseModelSnapshot =
        PersonalizedBaseModelSnapshot(
            personalizedBaseModelId = personalizedModelId
                ?: error("PersonalizedModelCatalog projection does not provide personalizedModelId."),
            personalizedBaseModelArtifactUri = personalizedModelArtifactRef
                ?: error("PersonalizedModelCatalog $personalizedModelId does not provide personalizedModelArtifactRef."),
            personalizedBaseModelArtifactDigest = personalizedModelArtifactDigest
                ?: error("PersonalizedModelCatalog $personalizedModelId does not provide personalizedModelArtifactDigest."),
        )

    private fun UUID.asStringFilter(): StringFilter = toString().asStringFilter()

    private fun String.asStringFilter(): StringFilter = StringFilter().apply {
        equals = this@asStringFilter
    }
}

private data class BaseModelSnapshot(
    val baseModelId: UUID,
    val baseModelArtifactUri: String,
    val baseModelRegistryRef: String,
    val baseModelPlugin: String,
    val baseModelFormat: String,
    val baseModelArtifactDigest: String,
    val baseModelSignatureUri: String?,
)

private data class PersonalizedBaseModelSnapshot(
    val personalizedBaseModelId: UUID,
    val personalizedBaseModelArtifactUri: String,
    val personalizedBaseModelArtifactDigest: String,
)

private data class RuntimeEngineProfileSnapshot(
    val runtimeEngineProfileId: UUID,
    val runtimeEngineProfileName: String?,
    val runtimeEnginePluginProfile: String,
    val runtimeEngineImage: String,
    val runtimeEngineImageDigest: String?,
)
