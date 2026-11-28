package jd.mg.ships.game

import java.util.concurrent.Callable
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.time.Duration

internal sealed interface MoveOutcome<out T> {
    data class Completed<T>(val value: T) : MoveOutcome<T>

    data class Failed(val error: Throwable) : MoveOutcome<Nothing>

    data object TimedOut : MoveOutcome<Nothing>
}

/**
 * Runs bot calls on a dedicated daemon thread and enforces the per-move time limit.
 *
 * A bot that never returns cannot block the game or keep the JVM alive.
 */
internal class MoveExecutor(private val timeLimit: Duration) : AutoCloseable {
    private val executor: ExecutorService = Executors.newSingleThreadExecutor { task ->
        Thread(task, "bot-move").apply { isDaemon = true }
    }

    fun <T> execute(move: () -> T): MoveOutcome<T> {
        val future = executor.submit(Callable(move))
        return try {
            MoveOutcome.Completed(future.get(timeLimit.inWholeMilliseconds, TimeUnit.MILLISECONDS))
        } catch (_: TimeoutException) {
            future.cancel(true)
            MoveOutcome.TimedOut
        } catch (e: ExecutionException) {
            MoveOutcome.Failed(e.cause ?: e)
        }
    }

    override fun close() {
        executor.shutdownNow()
    }
}
