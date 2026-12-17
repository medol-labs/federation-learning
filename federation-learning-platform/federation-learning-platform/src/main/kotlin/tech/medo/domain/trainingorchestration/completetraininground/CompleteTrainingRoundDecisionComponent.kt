package tech.medo.domain.trainingorchestration.completetraininground

import org.springframework.stereotype.Component
import org.springframework.data.jpa.domain.Specification
import tech.medo.domain.trainingorchestration.stoppingPolicy
import tech.medo.domain.trainingorchestration.evaluationConfig
import com.fasterxml.jackson.databind.ObjectMapper
import tech.medo.trainingorchestration.events.TrainingRoundCompletedEvent
import tech.medo.trainingorchestration.events.TrainingRoundFailedEvent
import tech.medo.trainingorchestration.events.TrainingJobQualityRejectedEvent
import tech.medo.trainingorchestration.events.TrainingJobCheckpointSelectedEvent
import tech.medo.trainingorchestration.domain.states.TrainingRoundStateEnum
import tech.medo.trainingorchestration.infrastructure.secondary.persistence.trainingroundprogressreadmodel.SpringDataTrainingRoundProgressReadModelRepository
import tech.medo.trainingorchestration.infrastructure.secondary.persistence.trainingroundprogressreadmodel.TrainingRoundProgressReadModelEntity
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.TrainingRunConfigurationCatalogReadModelRepository
import tech.medo.trainingorchestration.completetraininground.CompleteTrainingRoundDecision
import tech.medo.trainingorchestration.completetraininground.CompleteTrainingRoundCommand
import tech.medo.trainingorchestration.traininground.TrainingRoundState

@Component
class CompleteTrainingRoundDecisionComponent(
    private val configurations: TrainingRunConfigurationCatalogReadModelRepository,
    private val progress: SpringDataTrainingRoundProgressReadModelRepository
) : CompleteTrainingRoundDecision {
    override fun decide(command: CompleteTrainingRoundCommand, state: TrainingRoundState): List<Any> {
        if (state.nextRoundId != null || state.currentState == TrainingRoundStateEnum.Failed) return emptyList()
        require(state.evaluatedSampleCount != null) { "Global model evaluation is required before completion." }
        require(command.roundNumber in 1..command.maxRounds)
        require(state.trainingJobId == command.trainingJobId && state.roundNumber == command.roundNumber &&
            state.trainingRunConfigurationId == command.trainingRunConfigurationId && state.maxRounds == command.maxRounds &&
            state.aggregatedModelId == command.aggregatedModelId && state.modelArtifactDigest == command.modelArtifactDigest &&
            state.globalAccuracy?.compareTo(command.globalAccuracy) == 0) { "Round differs from the evaluated checkpoint" }
        val config = checkNotNull(configurations.findProjectionById(command.trainingRunConfigurationId))
        val policy = stoppingPolicy(config.selectionMetric, config.targetScore, config.patienceRounds,
            requireNotNull(state.minimumAccuracy), command.maxRounds, config.modelInputConfig)
        val score = if (policy.metric == "ACCURACY") command.globalAccuracy else {
            state.evaluationMetrics?.observations?.singleOrNull { it.metricCode == policy.metric }?.metricValue
        }
        val issue = state.qualityIssue() ?: state.thresholdIssue(config.evaluationConfig, config.modelInputConfig) ?: when {
            score == null -> "UNDEFINED_${policy.metric}"
            score.signum() < 0 || score > java.math.BigDecimal.ONE -> "INVALID_${policy.metric}"
            else -> null
        }
        val previous = if (command.roundNumber == 1) null else previousRound(command).also {
            check(it.trainingStopped == false && it.selectionMetric == policy.metric &&
                it.validationDatasetDigest == state.validationDatasetDigest &&
                it.validationDatasetVersion == state.validationDatasetVersion) {
                "Previous round stopped or validation context changed"
            }
        }
        val priorScore = previous?.bestScore
        val improved = issue == null && score != null && (priorScore == null || score > priorScore)
        val bestIteration = if (improved) command.roundNumber else previous?.bestIteration
        val bestScore = if (improved) score else priorScore
        if (bestScore == null && command.roundNumber == command.maxRounds) {
            val detail = "No eligible checkpoint after ${command.roundNumber} round(s). Last evaluation: $issue" +
                if (state.truePositiveCount != null) " (TP=${state.truePositiveCount}, TN=${state.trueNegativeCount}, " +
                    "FP=${state.falsePositiveCount}, FN=${state.falseNegativeCount})" else ""
            return listOf(
                TrainingRoundFailedEvent(command.trainingJobId, command.trainingRunConfigurationId,
                    command.featureSchemaId, command.roundId, requireNotNull(state.selectedRuntimeCount),
                    requireNotNull(state.minimumNodesPerRound), detail),
                TrainingJobQualityRejectedEvent(command.trainingJobId, command.roundId, "NO_ELIGIBLE_CHECKPOINT", detail)
            )
        }
        val reason = if (bestScore == null) "CONTINUE" else
            policy.reason(command.roundNumber, command.maxRounds, checkNotNull(bestIteration), bestScore)
        val completed = super.decide(command, state).single() as TrainingRoundCompletedEvent
        val result = completed.copy(
            trainingStopped = reason != "CONTINUE",
            stopReason = if (reason == "CONTINUE" && issue != null) issue else reason, selectionMetric = policy.metric,
            bestIteration = bestIteration, bestScore = bestScore,
            bestModelId = if (improved) command.aggregatedModelId else previous?.bestModelId,
            bestCheckpointDigest = if (improved) command.modelArtifactDigest else previous?.bestCheckpointDigest,
            bestEvaluationId = if (improved) command.roundId else previous?.bestEvaluationId,
            bestAccuracy = if (improved) command.globalAccuracy else previous?.bestAccuracy
        )
        if (!result.trainingStopped) return listOf(result)
        val receipt = TrainingJobCheckpointSelectedEvent(result.trainingJobId, result.roundId,
            checkNotNull(result.bestModelId), checkNotNull(result.bestCheckpointDigest),
            checkNotNull(result.bestAccuracy), checkNotNull(result.bestEvaluationId),
            result.trainingJobObjective, result.stopReason)
        return listOf(receipt, result)
    }

    private fun previousRound(command: CompleteTrainingRoundCommand): TrainingRoundProgressReadModelEntity {
        val prior = Specification<TrainingRoundProgressReadModelEntity> { root, _, cb ->
            cb.and(
                cb.equal(root.get<java.util.UUID>("trainingJobId"), command.trainingJobId),
                cb.equal(root.get<Int>("roundNumber"), command.roundNumber - 1),
                cb.isNotNull(root.get<Boolean>("trainingStopped"))
            )
        }
        return progress.findOne(prior).orElseThrow { IllegalStateException("Previous round checkpoint not projected yet") }
    }
}

private fun TrainingRoundState.thresholdIssue(raw: String?, mapping: String?): String? {
    if (raw.isNullOrBlank()) return null
    val limits = evaluationConfig(raw, mapping?.takeIf(String::isNotBlank)?.let { ObjectMapper().readTree(it) })
        .path("qualityGate").path("minimumMetrics")
    for ((code, limit) in limits.fields()) {
        val value = if (code == "ACCURACY") globalAccuracy else
            evaluationMetrics?.observations?.singleOrNull { it.metricCode == code }?.metricValue
        if (value == null) return "UNDEFINED_$code"
        if (value < limit.decimalValue() || value > java.math.BigDecimal.ONE) return "QUALITY_GATE_$code"
    }
    return null
}

private fun TrainingRoundState.qualityIssue(): String? {
    if ((evaluatedSampleCount ?: 0) <= 0) return "EMPTY_VALIDATION_SET"
    if (evaluationTaskType != null && evaluationTaskType != "BINARY_CLASSIFICATION") {
        val metrics = evaluationMetrics?.observations.orEmpty()
        val required = when (evaluationTaskType) {
            "SEGMENTATION" -> "DICE"
            "MULTICLASS_CLASSIFICATION", "MULTILABEL_CLASSIFICATION" -> "MACRO_F1"
            else -> return "UNKNOWN_EVALUATION_TASK"
        }
        if (metrics.singleOrNull { it.metricCode == "NON_DEGENERATE" }?.metricValue != java.math.BigDecimal.ONE)
            return "DEGENERATE_OR_UNVERIFIED_PREDICTIONS"
        return if ((metrics.singleOrNull { it.metricCode == required }?.metricValue?.signum() ?: 0) <= 0)
            "ZERO_OR_UNDEFINED_$required" else null
    }
    val counts = listOfNotNull(truePositiveCount, trueNegativeCount, falsePositiveCount, falseNegativeCount)
    if (counts.size != 4 || counts.any { it < 0 } || counts.sumOf { it.toLong() } != evaluatedSampleCount?.toLong()) {
        return "INVALID_BINARY_COUNTS"
    }
    val (tp, tn, fp, fn) = counts
    return when {
        (tp == 0 && fn == 0) || (tn == 0 && fp == 0) -> "SINGLE_CLASS_VALIDATION_SET"
        tp == 0 && fp == 0 -> "ALL_NEGATIVE_PREDICTIONS"
        tn == 0 && fn == 0 -> "ALL_POSITIVE_PREDICTIONS"
        tp == 0 -> "ZERO_RECALL"
        tn == 0 -> "ZERO_SPECIFICITY"
        else -> null
    }
}
