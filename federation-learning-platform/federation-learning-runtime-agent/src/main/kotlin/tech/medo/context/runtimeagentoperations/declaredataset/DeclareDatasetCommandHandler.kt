package tech.medo.runtimeagentoperations.declaredataset

import org.axonframework.messaging.commandhandling.annotation.CommandHandler
import org.axonframework.messaging.eventhandling.gateway.EventAppender
import org.springframework.stereotype.Component
import tech.medo.runtimeagentoperations.declaredataset.DeclareDatasetCommand
import tech.medo.runtimeagentoperations.declaredataset.DeclareDatasetInput
import tech.medo.runtimeagentoperations.declaredataset.DeclareDatasetService
import tech.medo.runtimeagentoperations.agentfeatureschemacatalog.AgentFeatureSchemaCatalogReadModelRepository





@Component
class DeclareDatasetCommandHandler(
    private val decision: DeclareDatasetDecision,
    private val declareDatasetService: DeclareDatasetService,
    private val agentFeatureSchemaCatalogReadModelRepository: AgentFeatureSchemaCatalogReadModelRepository
) {
    @CommandHandler
    fun handle(
        command: DeclareDatasetCommand,
        eventAppender: EventAppender
    ) {

        val agentFeatureSchemaCatalogReadModelSelection = agentFeatureSchemaCatalogReadModelRepository.findById(command.featureSchemaId)
        if (!(agentFeatureSchemaCatalogReadModelSelection != null && agentFeatureSchemaCatalogReadModelSelection.schemaStatus == "Published")) {
            throw tech.medo.shared.domain.CommandRejectedException(
                code = "SELECTION_NOT_ELIGIBLE",
                i18nKey = "errors.runtimeagentoperations.declareDataset.agentFeatureSchemaCatalog.notEligible",
                args = mapOf(
                    "command" to "Declare Dataset",
                    "projection" to "Agent Feature Schema Catalog",
                    "field" to "featureSchemaId",
                    "profile" to "Declare Dataset"
                ),
                message = "Agent Feature Schema Catalog selection is not eligible for Declare Dataset."
            )
        }
        val input = DeclareDatasetInput(datasetId = command.datasetId, organizationId = command.organizationId, organizationName = command.organizationName, featureSchemaId = command.featureSchemaId, featureDomain = command.featureDomain, featureSchemaVersion = command.featureSchemaVersion, datasetName = command.datasetName, datasetUsage = command.datasetUsage)
        val portResult = declareDatasetService.execute(input)

        eventAppender.append(decision.decide(command, portResult))

    }
}
