package tech.medo.infrastructure.secondary.runtimeagentoperations.agentdatasetprofile.reportagentdatasetmetadata

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import tech.medo.shared.security.MedolFeignSecurityConfiguration
import java.math.BigDecimal
import java.util.UUID

@FeignClient(
    name = "federationLearningPlatformRuntimeDatasetMetadataReportingClient",
    url = "\${runtime-agent.dataset-metadata-reporting.platform-url:http://localhost:8080}",
    configuration = [MedolFeignSecurityConfiguration::class]
)
interface PlatformRuntimeDatasetMetadataReportingClient {
    @PostMapping("/runtimedatasetmetadata/recordruntimedatasetreprofiledmetadata")
    fun recordRuntimeDatasetReprofiledMetadata(
        @RequestBody request: RecordRuntimeDatasetMetadataRequest
    ): RecordRuntimeDatasetMetadataResponse

    @PostMapping("/runtimedatasetmetadata/recordruntimedatasetmetadata")
    fun recordRuntimeDatasetMetadata(
        @RequestBody request: RecordRuntimeDatasetMetadataRequest
    ): RecordRuntimeDatasetMetadataResponse
}

data class RecordRuntimeDatasetMetadataRequest(
    val runtimeDatasetBindingId: UUID,
    val metadataReportId: UUID,
    val datasetId: UUID,
    val organizationId: UUID,
    val organizationName: String?,
    val runtimeId: UUID,
    val runtimeName: String?,
    val featureSchemaId: UUID,
    val featureDomain: String?,
    val featureSchemaVersion: String?,
    val datasetName: String,
    val sampleCount: Int,
    val featureCount: Int,
    val schemaCompatible: Boolean?,
    val labelCompatible: Boolean?,
    val missingValueRate: BigDecimal?,
    val duplicateRate: BigDecimal?,
    val qualityScore: BigDecimal?,
    val nonIidScore: BigDecimal?,
    val classBalanceScore: BigDecimal?
)

data class RecordRuntimeDatasetMetadataResponse(
    val metadataReportId: UUID? = null
)
