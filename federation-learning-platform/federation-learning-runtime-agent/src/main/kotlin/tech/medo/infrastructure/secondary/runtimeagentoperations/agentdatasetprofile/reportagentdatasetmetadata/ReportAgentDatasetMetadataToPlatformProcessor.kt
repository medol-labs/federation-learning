package tech.medo.infrastructure.secondary.runtimeagentoperations.agentdatasetprofile.reportagentdatasetmetadata

import feign.FeignException
import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import tech.medo.runtimeagentoperations.events.AgentDatasetMetadataReportedEvent
import tech.medo.runtimeagentoperations.events.AgentDatasetReprofiledEvent

@Component
class ReportAgentDatasetMetadataToPlatformProcessor(
    private val client: PlatformRuntimeDatasetMetadataReportingClient,
    private val properties: RuntimeDatasetMetadataReportingProperties
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @EventHandler
    fun on(event: AgentDatasetMetadataReportedEvent) =
        report(RecordRuntimeDatasetMetadataRequest(
            runtimeDatasetBindingId = event.runtimeDatasetBindingId,
            metadataReportId = event.metadataReportId,
            datasetId = event.datasetId,
            organizationId = event.organizationId,
            organizationName = event.organizationName,
            runtimeId = event.runtimeId,
            runtimeName = event.runtimeName,
            featureSchemaId = event.featureSchemaId,
            featureDomain = event.featureDomain,
            featureSchemaVersion = event.featureSchemaVersion,
            datasetName = event.datasetName,
            sampleCount = event.sampleCount,
            featureCount = event.featureCount,
            schemaCompatible = event.schemaCompatible,
            labelCompatible = event.labelCompatible,
            missingValueRate = event.missingValueRate,
            duplicateRate = event.duplicateRate,
            qualityScore = event.qualityScore,
            nonIidScore = event.nonIidScore,
            classBalanceScore = event.classBalanceScore
        ), client::recordRuntimeDatasetMetadata)

    @EventHandler
    fun on(event: AgentDatasetReprofiledEvent) =
        report(RecordRuntimeDatasetMetadataRequest(
            runtimeDatasetBindingId = event.runtimeDatasetBindingId,
            metadataReportId = event.metadataReportId,
            datasetId = event.datasetId,
            organizationId = event.organizationId,
            organizationName = event.organizationName,
            runtimeId = event.runtimeId,
            runtimeName = event.runtimeName,
            featureSchemaId = event.featureSchemaId,
            featureDomain = event.featureDomain,
            featureSchemaVersion = event.featureSchemaVersion,
            datasetName = event.datasetName,
            sampleCount = event.sampleCount,
            featureCount = event.featureCount,
            schemaCompatible = event.schemaCompatible,
            labelCompatible = event.labelCompatible,
            missingValueRate = event.missingValueRate,
            duplicateRate = event.duplicateRate,
            qualityScore = event.qualityScore,
            nonIidScore = event.nonIidScore,
            classBalanceScore = event.classBalanceScore
        ), client::recordRuntimeDatasetReprofiledMetadata)

    private fun report(
        request: RecordRuntimeDatasetMetadataRequest,
        submit: (RecordRuntimeDatasetMetadataRequest) -> RecordRuntimeDatasetMetadataResponse,
    ) {
        if (!properties.enabled) return

        try {
            logger.debug("Reporting runtime dataset metadata to platform. request={}", request)
            submit(request)
            logger.info(
                "Reported runtime dataset metadata to platform. metadataReportId={}, datasetId={}, runtimeId={}",
                request.metadataReportId,
                request.datasetId,
                request.runtimeId
            )
        } catch (ex: FeignException) {
            logger.warn(
                "Platform rejected runtime dataset metadata report. status={}, metadataReportId={}, datasetId={}, runtimeId={}",
                ex.status(),
                request.metadataReportId,
                request.datasetId,
                request.runtimeId,
                ex
            )
        } catch (ex: Exception) {
            logger.warn(
                "Platform runtime dataset metadata reporting unavailable. metadataReportId={}, datasetId={}, runtimeId={}",
                request.metadataReportId,
                request.datasetId,
                request.runtimeId,
                ex
            )
        }
    }
}
