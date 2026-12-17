package tech.medo.domain.trainingorchestration

import com.fasterxml.jackson.databind.ObjectMapper
import java.math.BigDecimal

internal data class StoppingPolicy(
    val metric: String,
    val target: BigDecimal?,
    val patience: Int?
) {
    fun reason(round: Int, limit: Int, bestIteration: Int, bestScore: BigDecimal): String = when {
        target != null && bestScore >= target -> "TARGET_REACHED"
        round >= limit -> "MAX_ROUNDS"
        patience != null && round - bestIteration >= patience -> "PATIENCE_EXHAUSTED"
        else -> "CONTINUE"
    }
}

internal fun stoppingPolicy(
    selectionMetric: String?, targetScore: BigDecimal?, patienceRounds: Int?,
    minimumAccuracy: BigDecimal, maxRounds: Int, mapping: String?
): StoppingPolicy {
    require(maxRounds > 0) { "maxRounds must be positive" }
    require(minimumAccuracy in BigDecimal.ZERO..BigDecimal.ONE) { "minimumAccuracy must be within [0,1]" }
    require(targetScore == null || targetScore in BigDecimal.ZERO..BigDecimal.ONE) { "targetScore must be within [0,1]" }
    require(patienceRounds == null || patienceRounds > 0) { "patienceRounds must be positive" }
    val metric = selectionMetric?.trim()?.uppercase().orEmpty().ifBlank { "ACCURACY" }
    if (metric != "ACCURACY") {
        val task = mapping?.takeIf(String::isNotBlank)?.let { ObjectMapper().readTree(it).path("taskType").textValue() }
        val supported = when (task) {
            "BINARY_CLASSIFICATION" -> setOf("F1", "PRECISION", "RECALL")
            "MULTICLASS_CLASSIFICATION", "MULTILABEL_CLASSIFICATION" -> setOf("MACRO_F1", "MICRO_F1")
            "SEGMENTATION" -> setOf("DICE", "IOU")
            else -> error("Specify modelInputConfig.taskType for $metric")
        }
        require(metric in supported) { "$metric is not supported for $task" }
    }
    return StoppingPolicy(metric, targetScore ?: minimumAccuracy.takeIf { metric == "ACCURACY" && it.signum() > 0 }, patienceRounds)
}
