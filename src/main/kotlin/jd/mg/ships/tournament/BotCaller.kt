package jd.mg.ships.tournament

import java.time.Duration
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

class BotCaller(
    private val timeLimit: Duration,
) {

    fun <T> call(action: () -> T): T {
        val future = BOT_EXECUTOR.submit(action)
        try {
            return future.get(timeLimit.toNanos(), TimeUnit.NANOSECONDS)
        } catch (exception: TimeoutException) {
            future.cancel(true)
            throw MoveTimeoutException(exception)
        } catch (exception: ExecutionException) {
            throw BotFailureException("Bot failed to make a move", exception.cause)
        }
    }

    companion object {
        private val BOT_EXECUTOR: ExecutorService = Executors.newSingleThreadExecutor(Thread.ofPlatform().daemon().factory())
    }
}

class MoveTimeoutException(cause: Throwable) : RuntimeException("Bot exceeded move time limit", cause)

class BotFailureException(message: String, cause: Throwable?) : RuntimeException(message, cause)

sealed class MoveOutcome<out T> {

    data class Accepted<T>(val value: T) : MoveOutcome<T>()

    data class Forfeited(val reason: GameEndReason) : MoveOutcome<Nothing>()
}
