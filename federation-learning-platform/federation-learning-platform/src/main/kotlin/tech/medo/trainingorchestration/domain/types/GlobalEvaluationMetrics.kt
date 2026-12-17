package tech.medo.trainingorchestration.domain.types

import tech.medo.trainingorchestration.domain.types.GlobalEvaluationMetric;


data class GlobalEvaluationMetrics(
    val observations: List<GlobalEvaluationMetric>
)
