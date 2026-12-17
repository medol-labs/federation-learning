package tech.medo.domain.trainingorchestration

import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.axonframework.messaging.commandhandling.gateway.CommandGateway
import org.mockito.Mockito
import org.springframework.data.jpa.domain.Specification
import tech.medo.trainingorchestration.infrastructure.secondary.persistence.trainingroundprogressreadmodel.*
import tech.medo.trainingorchestration.trainingrunconfigurationcatalog.*
import tech.medo.trainingorchestration.completetrainingjob.*
import tech.medo.domain.trainingorchestration.completetrainingjob.CompleteTrainingJobDecisionComponent
import tech.medo.trainingorchestration.trainingjob.TrainingJobState
import tech.medo.trainingorchestration.domain.states.TrainingRoundStateEnum
import tech.medo.trainingorchestration.submitglobalmodelevaluation.*
import tech.medo.trainingorchestration.retryglobalmodelevaluation.RetryGlobalModelEvaluationCommand
import tech.medo.domain.trainingorchestration.retryglobalmodelevaluation.RetryGlobalModelEvaluationDecisionComponent
import tech.medo.domain.trainingorchestration.submitglobalmodelevaluation.SubmitGlobalModelEvaluationDecisionComponent
import tech.medo.trainingorchestration.schedulenexttraininground.SelectNextRoundParticipantsWhenTrainingShouldContinueProcessor
import tech.medo.trainingorchestration.domain.types.GlobalEvaluationMetric
import tech.medo.trainingorchestration.domain.types.GlobalEvaluationMetrics
import tech.medo.domain.trainingorchestration.retrytrainingroundparticipantselection.RetryTrainingRoundParticipantSelectionDecisionComponent
import tech.medo.trainingorchestration.retrytrainingroundparticipantselection.RetryTrainingRoundParticipantSelectionCommand
import tech.medo.trainingorchestration.retrytrainingroundparticipantselection.SelectTrainingRoundParticipantsWhenRetryRequestedProcessor
import tech.medo.domain.trainingorchestration.completetraininground.CompleteTrainingRoundDecisionComponent
import tech.medo.domain.trainingorchestration.selecttrainingroundparticipants.SelectTrainingRoundParticipantsDecisionComponent
import tech.medo.trainingorchestration.completetraininground.CompleteTrainingRoundCommand
import tech.medo.trainingorchestration.events.*
import tech.medo.trainingorchestration.selecttrainingroundparticipants.*
import tech.medo.trainingorchestration.traininground.*

class RoundSchedulingRegressionTest {
    private val configs = Mockito.mock(TrainingRunConfigurationCatalogReadModelRepository::class.java)
    private val progress = Mockito.mock(SpringDataTrainingRoundProgressReadModelRepository::class.java)
    private val finish = CompleteTrainingRoundDecisionComponent(configs, progress)

    private fun evaluated(command: CompleteTrainingRoundCommand) = TrainingRoundState().apply {
        federationId = command.trainingJobId
        trainingJobId = command.trainingJobId
        roundNumber = command.roundNumber
        trainingRunConfigurationId = command.trainingRunConfigurationId
        maxRounds = command.maxRounds
        minimumAccuracy = command.minimumAccuracy
        evaluatedSampleCount = 10
        selectedRuntimeCount = 2
        minimumNodesPerRound = 2
        evaluationTaskType = "BINARY_CLASSIFICATION"
        truePositiveCount = 5
        trueNegativeCount = 5
        falsePositiveCount = 0
        falseNegativeCount = 0
        aggregatedModelId = command.aggregatedModelId
        modelArtifactDigest = command.modelArtifactDigest
        globalAccuracy = command.globalAccuracy
        validationDatasetDigest = "fixed"
    }

    private fun binaryCommand(limit: Int): CompleteTrainingRoundCommand {
        val id = UUID.randomUUID()
        Mockito.`when`(configs.findProjectionById(id)).thenReturn(TrainingRunConfigurationCatalogReadModelProjection())
        return CompleteTrainingRoundCommand(id, id, "binary", id, UUID.randomUUID(), 1, limit,
            BigDecimal("0.1"), id, "lstm", "result", "registry", "json", "digest", null, BigDecimal("0.647059"))
    }

    private fun collapsed(command: CompleteTrainingRoundCommand) = evaluated(command).apply {
        evaluatedSampleCount = 17
        truePositiveCount = 0
        trueNegativeCount = 11
        falseNegativeCount = 6
    }

    @Test
    fun noEligibleCheckpointFailsBothRoundAndJobOnlyOnce() {
        val command = binaryCommand(1)
        val state = collapsed(command)
        val events = finish.decide(command, state)
        val round = events.first() as TrainingRoundFailedEvent
        val job = events.last() as TrainingJobQualityRejectedEvent
        assertEquals(2, events.size)
        assertEquals("NO_ELIGIBLE_CHECKPOINT", job.stopReason)
        assertTrue(job.blockedReason.contains("ALL_NEGATIVE_PREDICTIONS"))
        assertEquals(round.failureReason, job.blockedReason)
        val replayed = TrainingJobState().apply { evolve(job) }
        assertEquals("Failed", replayed.currentState?.name)
        val late = CompleteTrainingJobCommand(command.trainingJobId, command.roundId, command.aggregatedModelId,
            command.modelArtifactDigest, command.globalAccuracy, command.roundId, "binary", "TARGET_REACHED")
        assertThrows(IllegalArgumentException::class.java) { CompleteTrainingJobDecisionComponent().decide(late, replayed) }
        state.evolve(round)
        assertTrue(finish.decide(command, state).isEmpty())
    }

    @Test
    fun collapsedFirstRoundCanRecoverButCannotWinOnAccuracy() {
        val command = binaryCommand(2)
        val first = finish.decide(command, collapsed(command)).single() as TrainingRoundCompletedEvent
        assertFalse(first.trainingStopped)
        assertNull(first.bestModelId)
        assertNull(first.bestScore)
        assertEquals("ALL_NEGATIVE_PREDICTIONS", first.stopReason)
        val gateway = Mockito.mock(CommandGateway::class.java)
        CompleteJobWhenTrainingStopCriteriaMetProcessor(gateway).on(first)
        Mockito.verifyNoInteractions(gateway)
        val prior = TrainingRoundProgressReadModelEntity().apply {
            trainingStopped = false
            selectionMetric = "ACCURACY"
            validationDatasetDigest = "fixed"
        }
        Mockito.`when`(progress.findOne(Mockito.any<Specification<TrainingRoundProgressReadModelEntity>>()))
            .thenReturn(java.util.Optional.of(prior))
        val second = command.copy(roundNumber = 2, roundId = first.nextRoundId, aggregatedModelId = UUID.randomUUID())
        assertTrue(finish.decide(second, collapsed(second)).last() is TrainingJobQualityRejectedEvent)
        val valid = second.copy(globalAccuracy = BigDecimal.ONE)
        val outcome = finish.decide(valid, evaluated(valid))
        val recovered = outcome.last() as TrainingRoundCompletedEvent
        val job = TrainingJobState()
        val publish = CompleteTrainingJobCommand(valid.trainingJobId, valid.roundId, valid.aggregatedModelId,
            valid.modelArtifactDigest, valid.globalAccuracy, valid.roundId, "binary", recovered.stopReason)
        val completion = CompleteTrainingJobDecisionComponent()
        assertThrows(IllegalArgumentException::class.java) { completion.decide(publish, job) }
        job.evolve(outcome.first() as TrainingJobCheckpointSelectedEvent)
        assertThrows(IllegalArgumentException::class.java) { completion.decide(publish.copy(finalModelId = UUID.randomUUID()), job) }
        assertTrue(completion.decide(publish, job).single() is TrainingJobCompletedEvent)
        assertEquals(2, recovered.bestIteration)
        assertEquals(valid.aggregatedModelId, recovered.bestModelId)
        assertEquals("TARGET_REACHED", recovered.stopReason)
        prior.apply {
            bestIteration = 1
            bestScore = BigDecimal("0.05")
            bestAccuracy = bestScore
            bestModelId = command.aggregatedModelId
            bestEvaluationId = command.roundId
            bestCheckpointDigest = "earlier"
        }
        val retained = finish.decide(second, collapsed(second)).last() as TrainingRoundCompletedEvent
        assertEquals(command.aggregatedModelId, retained.bestModelId)
        assertEquals("MAX_ROUNDS", retained.stopReason)
    }

    @Test
    fun binaryChecksAreTaskSpecific() {
        val command = binaryCommand(2)
        fun reason(change: TrainingRoundState.() -> Unit) =
            (finish.decide(command, evaluated(command).apply(change)).last() as TrainingRoundCompletedEvent).stopReason
        assertEquals("ALL_POSITIVE_PREDICTIONS", reason { trueNegativeCount = 0; falsePositiveCount = 5 })
        assertEquals("SINGLE_CLASS_VALIDATION_SET", reason { truePositiveCount = 0; trueNegativeCount = 10 })
        assertEquals("INVALID_BINARY_COUNTS", reason { truePositiveCount = null })
        assertEquals("ZERO_RECALL", reason { truePositiveCount = 0; falseNegativeCount = 4; falsePositiveCount = 1 })
        assertEquals("DEGENERATE_OR_UNVERIFIED_PREDICTIONS", reason { evaluationTaskType = "SEGMENTATION" })
        assertEquals("TARGET_REACHED", reason {
            evaluationTaskType = "SEGMENTATION"
            evaluationMetrics = GlobalEvaluationMetrics(listOf(GlobalEvaluationMetric("DICE", BigDecimal.ONE),
                GlobalEvaluationMetric("NON_DEGENERATE", BigDecimal.ONE)))
        })
        Mockito.`when`(configs.findProjectionById(command.trainingRunConfigurationId))
            .thenReturn(TrainingRunConfigurationCatalogReadModelProjection().apply {
                evaluationConfig = """{"mode":"CENTRAL_VALIDATION","qualityGate":{"minimumMetrics":{"RECALL":0.75}}}"""
                modelInputConfig = """{"taskType":"BINARY_CLASSIFICATION"}"""
            })
        assertEquals("QUALITY_GATE_RECALL", reason {
            evaluationMetrics = GlobalEvaluationMetrics(listOf(GlobalEvaluationMetric("RECALL", BigDecimal("0.5"))))
        })
        Mockito.`when`(configs.findProjectionById(command.trainingRunConfigurationId))
            .thenReturn(TrainingRunConfigurationCatalogReadModelProjection().apply {
                selectionMetric = "PRECISION"
                modelInputConfig = """{"taskType":"BINARY_CLASSIFICATION"}"""
            })
        assertEquals("UNDEFINED_PRECISION", reason {})
    }

    @Test
    fun evaluationFailuresAreBoundedAndNeverPublishArtifacts() {
        val id = UUID.randomUUID()
        val cmd = SubmitGlobalModelEvaluationCommand(id, id, "binary", id, id, 1, 2, BigDecimal.ZERO,
            id, "lr", "uri", "registry", "json", "digest", null)
        val state = TrainingRoundState().apply {
            currentState = TrainingRoundStateEnum.EvaluatingGlobalModel
            trainingJobId = id
            trainingRunConfigurationId = id
            featureSchemaId = id
            roundId = id
            aggregatedModelId = id
            trainingJobObjective = "binary"
            roundNumber = 1
            maxRounds = 2
            minimumAccuracy = BigDecimal.ZERO
            modelPlugin = "lr"
            modelFormat = "json"
            aggregatedModelArtifactUri = "uri"
            aggregatedModelRegistryRef = "registry"
            modelArtifactDigest = "digest"
            selectedRuntimeCount = 2
            minimumNodesPerRound = 2
        }
        val retry = RetryGlobalModelEvaluationDecisionComponent()
        val request = RetryGlobalModelEvaluationCommand(id, id)
        fun failEvaluation() = SubmitGlobalModelEvaluationDecisionComponent().decide(cmd, state,
            SubmitGlobalModelEvaluationResult.Unavailable("Unavailable"), LocalDateTime.now())
        for (attempt in 1..3) {
            val events = failEvaluation()
            val failure = events.first() as GlobalModelEvaluationFailedEvent
            state.evolve(failure)
            assertEquals(attempt, failure.evaluationFailures)
            if (attempt < 3) {
                assertTrue(failEvaluation().isEmpty())
                val next = retry.decide(request, state).single() as GlobalModelEvaluationRetryRequestedEvent
                assertEquals(cmd.modelArtifactDigest, next.modelArtifactDigest)
                state.evolve(next)
            } else {
                assertEquals("EVALUATION_FAILED", (events.last() as TrainingJobQualityRejectedEvent).stopReason)
                state.evolve(events[1] as TrainingRoundFailedEvent)
            }
            assertThrows(IllegalArgumentException::class.java) { retry.decide(request, state) }
        }
    }

    @Test
    fun stoppingBoundaries() {
        val accuracy = stoppingPolicy(null, null, null, BigDecimal("0.8"), 4, null)
        assertEquals("TARGET_REACHED", accuracy.reason(2, 4, 2, BigDecimal("0.80")))
        assertEquals("MAX_ROUNDS", accuracy.reason(4, 4, 1, BigDecimal("0.7")))
        assertEquals("CONTINUE", accuracy.reason(2, 4, 1, BigDecimal("0.7")))
        assertThrows(IllegalArgumentException::class.java) { stoppingPolicy(null, null, 0, BigDecimal.ZERO, 4, null) }
        assertThrows(IllegalArgumentException::class.java) {
            stoppingPolicy("DICE", null, 2, BigDecimal.ZERO, 4, """{"taskType":"BINARY_CLASSIFICATION"}""")
        }
    }

    @Test
    fun patiencePublishesEarlierF1WinnerEvenWhenLatestAccuracyIsHigher() {
        val id = UUID.randomUUID()
        val command = CompleteTrainingRoundCommand(id, id, "binary", id, UUID.randomUUID(), 3, 5,
            BigDecimal("0.7"), UUID.randomUUID(), "lr", "result", "registry", "json", "latest", null, BigDecimal.ONE)
        val state = evaluated(command).apply {
            evaluationMetrics = GlobalEvaluationMetrics(listOf(GlobalEvaluationMetric("F1", BigDecimal("0.8"))))
        }
        Mockito.`when`(configs.findProjectionById(id)).thenReturn(TrainingRunConfigurationCatalogReadModelProjection().apply {
            selectionMetric = "F1"
            modelInputConfig = """{"taskType":"BINARY_CLASSIFICATION"}"""
            patienceRounds = 2
        })
        val prior = TrainingRoundProgressReadModelEntity().apply {
            trainingStopped = false
            selectionMetric = "F1"
            validationDatasetDigest = "fixed"
            bestIteration = 1
            bestScore = BigDecimal("0.8")
            bestModelId = UUID.randomUUID()
            bestEvaluationId = UUID.randomUUID()
            bestCheckpointDigest = "winner"
            bestAccuracy = BigDecimal("0.75")
        }
        Mockito.`when`(progress.findOne(Mockito.any<Specification<TrainingRoundProgressReadModelEntity>>()))
            .thenReturn(java.util.Optional.of(prior))
        val completed = finish.decide(command, state).last() as TrainingRoundCompletedEvent
        assertEquals("PATIENCE_EXHAUSTED", completed.stopReason)
        val gateway = Mockito.mock(CommandGateway::class.java, Mockito.RETURNS_DEEP_STUBS)
        SelectNextRoundParticipantsWhenTrainingShouldContinueProcessor(gateway).on(completed)
        Mockito.verifyNoInteractions(gateway)
        CompleteJobWhenTrainingStopCriteriaMetProcessor(gateway).on(completed)
        Mockito.verify(gateway).send(CompleteTrainingJobCommand(
            trainingJobId = id, finalRoundId = command.roundId, finalModelId = prior.bestModelId!!,
            finalModelArtifactDigest = "winner", finalGlobalAccuracy = prior.bestAccuracy!!,
            finalEvaluationReportId = prior.bestEvaluationId!!, trainingJobObjective = "binary",
            stopReason = "PATIENCE_EXHAUSTED"
        ))
        state.validationDatasetDigest = "changed"
        assertThrows(IllegalStateException::class.java) { finish.decide(command, state) }
    }

    @Test
    fun retryRedispatchesOriginalSelectionContext() {
        val original = SelectTrainingRoundParticipantsCommand(
            UUID.randomUUID(), UUID.randomUUID(), 1, UUID.randomUUID(), "Federation",
            UUID.randomUUID(), "Configuration", UUID.randomUUID(), "Features", "v1", "binary"
        )
        val failed = SelectTrainingRoundParticipantsDecisionComponent().decide(
            original, TrainingRoundTrainingJobIdPreviousRoundNumberReservationState(),
            SelectTrainingRoundParticipantsResult.Unavailable(failureReason = "Not ready"), LocalDateTime.now()
        ).single() as TrainingRoundParticipantSelectionFailedEvent
        val retry = RetryTrainingRoundParticipantSelectionDecisionComponent().decide(
            RetryTrainingRoundParticipantSelectionCommand(original.trainingJobId, original.roundId),
            TrainingRoundState().evolve(failed)
        ).single() as TrainingRoundParticipantSelectionRetryRequestedEvent
        val gateway = Mockito.mock(CommandGateway::class.java, Mockito.RETURNS_DEEP_STUBS)
        SelectTrainingRoundParticipantsWhenRetryRequestedProcessor(gateway).on(retry)
        Mockito.verify(gateway).send(original)
    }

    @Test
    fun repeatedEvaluationAndRepeatedSelectionDoNotForkTheRound() {
        val id = UUID.randomUUID()
        val first = UUID.randomUUID()
        val command = CompleteTrainingRoundCommand(id, id, "binary", id, first, 1, 2,
            BigDecimal.ZERO, id, "lr", "result", "registry", "json", "digest", null, BigDecimal.ONE)
        val state = evaluated(command)
        Mockito.`when`(configs.findProjectionById(id)).thenReturn(TrainingRunConfigurationCatalogReadModelProjection())
        val completed = finish.decide(command, state).single() as TrainingRoundCompletedEvent
        assertFalse(completed.trainingStopped)
        assertEquals(command.aggregatedModelId, completed.bestModelId)
        assertNotEquals(first, completed.nextRoundId)
        val mapper = com.fasterxml.jackson.databind.ObjectMapper().findAndRegisterModules()
        val legacy = mapper.valueToTree<com.fasterxml.jackson.databind.node.ObjectNode>(completed)
        legacy.remove("nextRoundId")
        legacy.remove(listOf("trainingStopped", "bestModelId", "bestIteration", "bestScore"))
        val restored = mapper.treeToValue(legacy, TrainingRoundCompletedEvent::class.java)
        assertEquals(completed.bestModelId, restored.bestModelId)
        assertNotEquals(first, restored.nextRoundId)
        assertEquals(restored, mapper.treeToValue(legacy, TrainingRoundCompletedEvent::class.java))
        assertEquals("roundId", TrainingRoundState::class.java.getAnnotation(org.axonframework.extension.spring.stereotype.EventSourced::class.java).tagKey)
        state.evolve(completed)
        assertTrue(finish.decide(command, state).isEmpty())

        val select = SelectTrainingRoundParticipantsCommand(id, completed.nextRoundId, 1, id, null, id, null, id, null, null, "binary")
        val reservation = TrainingRoundTrainingJobIdPreviousRoundNumberReservationState()
        val result = SelectTrainingRoundParticipantsResult.Succeeded(2, 2, BigDecimal.ZERO, "avg",
            null, null, null, null, null, 1, false, listOf(id), listOf(id), emptyList(), 1, 1)
        val decision = SelectTrainingRoundParticipantsDecisionComponent()
        val now = LocalDateTime.now()
        val events = decision.decide(select, reservation, result, now)
        assertEquals(completed.nextRoundId, events.filterIsInstance<TrainingRoundParticipantsSelectedEvent>().single().roundId)
        reservation.evolve(events.filterIsInstance<TrainingRoundTrainingJobIdPreviousRoundNumberReservedEvent>().single())
        val duplicate = select.copy(roundId = UUID.randomUUID())
        assertEquals(select.trainingRoundTrainingJobIdPreviousRoundNumberSelection, duplicate.trainingRoundTrainingJobIdPreviousRoundNumberSelection)
        assertTrue(decision.decide(duplicate, reservation, result, now).isEmpty())
    }
}
