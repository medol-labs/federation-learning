package tech.medo.infrastructure.secondary.trainingorchestration

import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionException
import java.util.concurrent.TimeUnit
import org.axonframework.eventsourcing.eventstore.AppendEventsTransactionRejectedException
import org.axonframework.eventsourcing.eventstore.ConsistencyMarker
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class RoundUpdateDispatchInterceptorTest {
    private val queue = RoundUpdateDispatchInterceptor()
    private val round = UUID.randomUUID()

    @Test
    fun waitsForCommitButNotForAnotherRound() {
        val commit = CompletableFuture<Int>()
        queue.enqueue(round) { commit }
        var started = false
        val next = queue.enqueue(round) {
            started = true
            CompletableFuture.completedFuture(2)
        }
        assertFalse(started)
        assertEquals(3, queue.enqueue(UUID.randomUUID()) { CompletableFuture.completedFuture(3) }.join())
        commit.complete(1)
        assertEquals(2, next.get(2, TimeUnit.SECONDS))
    }

    @Test
    fun aBusinessFailureReleasesTheNextSubmissionWithoutRetry() {
        var calls = 0
        val failed = queue.enqueue<Int>(round) { calls++; throw IllegalArgumentException("invalid") }
        assertThrows(CompletionException::class.java) { failed.join() }
        assertEquals(1, calls)
        assertEquals(2, queue.enqueue(round) { CompletableFuture.completedFuture(2) }.join())
    }

    @Test
    fun retriesOnlyConfirmedAppendConflictsAndStopsAfterThreeRetries() {
        fun conflict() = AppendEventsTransactionRejectedException.conflictingEventsDetected(ConsistencyMarker.INFINITY)
        var calls = 0
        val recovered = queue.enqueue<Int>(round) {
            if (++calls == 1) CompletableFuture.failedFuture<Int>(CompletionException(conflict()))
            else CompletableFuture.completedFuture(42)
        }
        assertEquals(42, recovered.get(2, TimeUnit.SECONDS))
        calls = 0
        val failed = queue.enqueue<Int>(round) { calls++; CompletableFuture.failedFuture(conflict()) }
        assertThrows(CompletionException::class.java) { failed.orTimeout(2, TimeUnit.SECONDS).join() }
        assertEquals(4, calls)
    }
}
