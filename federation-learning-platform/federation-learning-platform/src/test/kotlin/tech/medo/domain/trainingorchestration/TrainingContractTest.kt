package tech.medo.domain.trainingorchestration

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class TrainingContractTest {
    @Test
    fun profileMustProvideSelectedPlugin() {
        validateRuntimeProfile("PYTORCH_LSTM_CLASSIFIER", "tabular")
        assertThrows<IllegalArgumentException> { validateRuntimeProfile("PYTORCH_LSTM_CLASSIFIER", "vision") }
    }

    @Test
    fun testCannotReuseValidationContent() {
        fun plan(hash: String) = """{"mode":"CENTRAL_VALIDATION",
            "validationDataset":{"id":"validation","version":"v1","sha256":"${"a".repeat(64)}"},
            "testDataset":{"id":"test","version":"v1","sha256":"$hash"}}"""
        evaluationConfig(plan("b".repeat(64)), null)
        assertThrows<IllegalArgumentException> { evaluationConfig(plan("a".repeat(64)), null) }
    }
}
