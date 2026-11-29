package jd.mg.ships.tournament.game

import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.time.Duration

class MoveExecutor(
    private val timeLimit: Duration,
) : AutoCloseable {

    private val executor = Executors.newSingleThreadExecutor(Thread.ofPlatform().daemon().factory())

    fun <T> execute(move: () -> T): MoveOutcome<T> {
        val future = executor.submit(move)
        return try {
            val outcome = future.get(timeLimit.inWholeMilliseconds, TimeUnit.MILLISECONDS)
            MoveOutcome.Completed(outcome)
        } catch (_: TimeoutException) {
            future.cancel(true)
            MoveOutcome.TimedOut
        } catch (_: ExecutionException) {
            MoveOutcome.Failed
        }
    }

    override fun close() {
        executor.shutdownNow()
    }
}

sealed class MoveOutcome<out T> {
    data class Completed<T>(val value: T) : MoveOutcome<T>()

    data object Failed : MoveOutcome<Nothing>()

    data object TimedOut : MoveOutcome<Nothing>()
}
