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
    val logFile = Path.of(GameLogger.fileName(LocalDateTime.now()))
    GameLogger(Files.newBufferedWriter(logFile)).use { gameLogger ->
        GameEngine(
            player1 = ProbabilityBot(),
            player2 = ProbabilityBot(),
            listener = CompositeGameListener(gameLogger, ConsoleWarnings),
        ).play()
    }
}

private object ConsoleWarnings : GameListener {
    override fun onWarning(player: Player, message: String) {
        System.err.println("$player: $message")
    }
}
