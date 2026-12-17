package tech.medo.trainingorchestration.domain.types

import java.math.BigDecimal;


data class GlobalEvaluationMetric(
    val metricCode: String,
    val metricValue: BigDecimal?
)
