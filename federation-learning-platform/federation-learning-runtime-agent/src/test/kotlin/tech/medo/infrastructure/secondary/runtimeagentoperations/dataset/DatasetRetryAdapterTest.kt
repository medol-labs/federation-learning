package tech.medo.infrastructure.secondary.runtimeagentoperations.dataset

import java.math.BigDecimal
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import tech.medo.runtimeagentoperations.datasetcapability.*
import tech.medo.runtimeagentoperations.profileagentdataset.*
import tech.medo.runtimeagentoperations.reprofileagentdataset.*
import tech.medo.runtimeagentoperations.retrydatasetcontractvalidation.*
import tech.medo.runtimeagentoperations.revalidateagentdatasetaccess.*
import tech.medo.runtimeagentoperations.runtimedatasetbindingcatalog.*
import tech.medo.runtimeagentoperations.validateagentdatasetaccess.*
import tech.medo.runtimeagentoperations.validatedatasetcontract.*

class DatasetRetryAdapterTest {
    private val bindings = mock(RuntimeDatasetBindingCatalogReadModelRepository::class.java)
    private val datasets = mock(DatasetCapabilityReadModelRepository::class.java)
    private val access = mock(ValidateAgentDatasetAccessService::class.java)
    private val profile = mock(ProfileAgentDatasetService::class.java)
    private val contract = mock(ValidateDatasetContractService::class.java)
    private val adapter = DatasetRetryAdapter(bindings, datasets, access, profile, contract)
    private val binding = UUID.randomUUID()
    private val dataset = UUID.randomUUID()
    private val schema = UUID.randomUUID()
    private val report = UUID.randomUUID()

    @Test
    fun reusesBindingAndPropagatesFreshResults() {
        val org = UUID.randomUUID()
        val runtime = UUID.randomUUID()
        val validation = UUID.randomUUID()
        `when`(bindings.findById(binding)).thenReturn(RuntimeDatasetBindingCatalogReadModelProjection().apply {
            runtimeDatasetBindingId = binding
            datasetId = dataset
            organizationId = org
            runtimeId = runtime
            featureSchemaId = schema
            datasetName = "test"
            filePath = "test.csv"
            dataFormat = "CSV"
        }.toReadModel())
        `when`(access.execute(ValidateAgentDatasetAccessInput(
            validation, binding, dataset, org, null, schema, null, null, "test", runtime, null, "test.csv", "CSV",
        ))).thenReturn(ValidateAgentDatasetAccessResult.Succeeded(true, true, true))
        assertEquals(RevalidateAgentDatasetAccessResult.Succeeded(true, true, true),
            adapter.execute(RevalidateAgentDatasetAccessInput(validation, binding)))
        `when`(profile.execute(ProfileAgentDatasetInput(
            report, binding, dataset, org, null, schema, null, null, "test", runtime, null,
        ))).thenReturn(ProfileAgentDatasetResult.Rejected("invalid header"))
        assertEquals(ReprofileAgentDatasetResult.Rejected("invalid header"),
            adapter.execute(ReprofileAgentDatasetInput(report, binding)))
    }

    @Test
    fun contractRetryUsesPersistedReportAndReturnsRecomputedScores() {
        val request = RetryDatasetContractValidationInput(dataset)
        assertTrue(adapter.execute(request) is RetryDatasetContractValidationResult.Unavailable)
        verifyNoInteractions(contract)
        `when`(datasets.findById(dataset)).thenReturn(DatasetCapabilityReadModelProjection().apply {
            datasetId = dataset
            metadataReportId = report
            featureSchemaId = schema
        }.toReadModel())
        val quality = BigDecimal("0.94")
        val skew = BigDecimal("0.12")
        `when`(contract.execute(ValidateDatasetContractInput(dataset, report, schema)))
            .thenReturn(ValidateDatasetContractResult.Succeeded(true, true, quality, skew))
        assertEquals(RetryDatasetContractValidationResult.Succeeded(true, true, quality, skew), adapter.execute(request))
    }
}
