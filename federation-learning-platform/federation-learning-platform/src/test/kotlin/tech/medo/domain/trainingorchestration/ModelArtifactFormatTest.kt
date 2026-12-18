package tech.medo.domain.trainingorchestration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ModelArtifactFormatTest {
    @Test
    fun resolvesOnlyUnambiguousDefaults() {
        assertEquals("JSON", modelArtifactFormat("SKLEARN_LOGISTIC_REGRESSION", null))
        assertEquals("PYTORCH_STATE_DICT", modelArtifactFormat("PYTORCH_LSTM_CLASSIFIER", " "))
        assertEquals("PYTORCH_STATE_DICT", modelArtifactFormat("DENSENET", " pytorch_state_dict "))
        assertThrows<IllegalArgumentException> { modelArtifactFormat("DENSENET", null) }
        assertThrows<IllegalArgumentException> { modelArtifactFormat("PYTORCH_LSTM_CLASSIFIER", "JSON") }
        assertThrows<IllegalArgumentException> { modelArtifactFormat("unknown", "JSON") }
    }
}
