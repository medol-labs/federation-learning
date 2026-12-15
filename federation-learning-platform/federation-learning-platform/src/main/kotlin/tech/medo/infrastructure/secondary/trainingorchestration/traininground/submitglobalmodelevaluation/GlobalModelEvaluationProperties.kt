package tech.medo.infrastructure.secondary.trainingorchestration.traininground.submitglobalmodelevaluation

import java.time.Duration
import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("platform.runtime.evaluation")
data class GlobalModelEvaluationProperties(
    val mode: String = "remote",
    val namespace: String = "default",
    val nodeName: String = "",
    val serviceAccountName: String = "global-evaluation-engine",
    val datasetHostPath: String = "/data/federation-learning/evaluation",
    val startupTimeout: Duration = Duration.ofMinutes(5),
    val executionTimeout: Duration = Duration.ofMinutes(5),
    val pollInterval: Duration = Duration.ofSeconds(1)
)
