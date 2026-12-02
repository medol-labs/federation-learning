package tech.medo.domain.trainingorchestration

import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class ParticipantAggregationConfigurationTest {
    @org.junit.jupiter.api.Test
    fun checksCapabilitiesBeforeAcceptingTrainingConfigurations() {
        validatePluginCombination("FEDPER", "PYTORCH_STATE_DICT", false, "GLOBAL_ONLY", "RESNET")
        assertThrows(IllegalArgumentException::class.java) {
            validatePluginCombination("FEDPER", "PYTORCH_STATE_DICT", false, "GLOBAL_ONLY", "TABNET")
        }
        assertThrows(IllegalArgumentException::class.java) {
            validatePluginCombination("FEDREP", "PYTORCH_STATE_DICT", false, "GLOBAL_ONLY", "DENSENET121")
        }
    }
    @ParameterizedTest
    @ValueSource(strings = ["FEDAMP", "HARMOFGL_V2"])
    fun requiresCompatibleFormatAndExplicitPlaintext(algorithm: String) {
        validateParticipantAggregation(algorithm, "PYTORCH_STATE_DICT", false, "GLOBAL_ONLY")
        for (secure in listOf(true, null)) {
            assertThrows(IllegalArgumentException::class.java) {
                validateParticipantAggregation(algorithm, "PYTORCH_STATE_DICT", secure, "GLOBAL_ONLY")
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            validateParticipantAggregation(algorithm, "JSON", false, "GLOBAL_ONLY")
        }
    }
}
