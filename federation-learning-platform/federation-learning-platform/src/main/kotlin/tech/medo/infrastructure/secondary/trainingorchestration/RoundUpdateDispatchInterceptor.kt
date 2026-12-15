package tech.medo.infrastructure.secondary.trainingorchestration

import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import org.axonframework.eventsourcing.eventstore.AppendEventsTransactionRejectedException
import org.axonframework.messaging.commandhandling.CommandMessage
import org.axonframework.messaging.core.DelayedMessageStream
import org.axonframework.messaging.core.Message
import org.axonframework.messaging.core.MessageDispatchInterceptor
import org.axonframework.messaging.core.MessageDispatchInterceptorChain
import org.axonframework.messaging.core.MessageStream
import org.axonframework.messaging.core.unitofwork.ProcessingContext
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import tech.medo.trainingorchestration.evaluatemodelupdatesubmission.EvaluateModelUpdateSubmissionCommand
import tech.medo.trainingorchestration.submitmodelupdatesubmission.SubmitModelUpdateSubmissionCommand

@Component
class RoundUpdateDispatchInterceptor : MessageDispatchInterceptor<CommandMessage> {
    private val log = LoggerFactory.getLogger(javaClass)
    private val tails = ConcurrentHashMap<UUID, CompletableFuture<Unit>>()

    override fun interceptOnDispatch(
        message: CommandMessage,
        context: ProcessingContext?,
        chain: MessageDispatchInterceptorChain<CommandMessage>
    ): MessageStream<*> {
        val roundId = when (val command = message.payload()) {
            is SubmitModelUpdateSubmissionCommand -> command.roundId
            is EvaluateModelUpdateSubmissionCommand -> command.roundId
            else -> return chain.proceed(message, context)
        }
        return DelayedMessageStream.create(enqueue(roundId) {
            chain.proceed(message, context).cast<Message>().first().asCompletableFuture()
        }.thenApply<MessageStream<Message>> { entry ->
            if (entry == null) MessageStream.empty<Message>()
            else MessageStream.just(entry.message()) { entry }
        })
    }

    // Keep the slot through the async append, not just through the decision method.
    internal fun <T> enqueue(roundId: UUID, dispatch: () -> CompletableFuture<T>): CompletableFuture<T> {
        val done = CompletableFuture<Unit>()
        val previous = tails.put(roundId, done) ?: CompletableFuture.completedFuture(Unit)
        val result = previous.thenCompose { attempt(roundId, 0, dispatch) }
        result.whenComplete { _, _ ->
            tails.remove(roundId, done)
            done.complete(Unit)
        }
        return result
    }

    private fun <T> attempt(roundId: UUID, retry: Int, dispatch: () -> CompletableFuture<T>): CompletableFuture<T> =
        CompletableFuture.completedFuture(Unit).thenCompose { dispatch() }.exceptionallyCompose { error ->
            // A competing platform instance can still win. Redispatch to reload state, never replay a stale append.
            if (retry >= 3 || generateSequence(error) { it.cause }.none { it is AppendEventsTransactionRejectedException }) {
                CompletableFuture.failedFuture(error)
            } else {
                log.info("Retrying conflicting model update roundId={} retry={}", roundId, retry + 1)
                val delay = CompletableFuture.delayedExecutor(25L shl retry, TimeUnit.MILLISECONDS)
                CompletableFuture.completedFuture(Unit).thenComposeAsync({ attempt(roundId, retry + 1, dispatch) }, delay)
            }
        }
}
