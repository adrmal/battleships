package jd.mg.ships

import jd.mg.ships.bot.ProbabilityBot
import jd.mg.ships.game.CompositeGameListener
import jd.mg.ships.game.GameEngine
import jd.mg.ships.game.GameListener
import jd.mg.ships.game.GameLogger
import jd.mg.ships.game.Player
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDateTime

/**
 * Plays one game between two instances of [ProbabilityBot] and writes the log to the working directory.
 */
fun main() {
    buildGameLogger().use { gameLogger ->
        val gameEngine = GameEngine(
            player1 = ProbabilityBot(),
            player2 = ProbabilityBot(),
            listener = CompositeGameListener(gameLogger, ConsoleWarnings),
        )
        gameEngine.play()
    }
}

private fun buildGameLogger(): GameLogger {
    val logFilePath = Path.of(GameLogger.fileName(LocalDateTime.now()))
    val logFile = Files.newBufferedWriter(logFilePath)
    return GameLogger(logFile)
}

private object ConsoleWarnings : GameListener {
    override fun onWarning(player: Player, message: String) {
        System.err.println("$player: $message")
    }
}
