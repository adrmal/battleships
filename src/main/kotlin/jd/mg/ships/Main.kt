package jd.mg.ships

import jd.mg.ships.bot.ProbabilityBot
import jd.mg.ships.game.CompositeGameListener
import jd.mg.ships.game.GameEngine
import jd.mg.ships.game.GameListener
import jd.mg.ships.game.GameLogWriter
import jd.mg.ships.game.Player
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDateTime

/**
 * Plays one game between two instances of [ProbabilityBot] and writes the log to the working directory.
 */
fun main() {
    val logFile = Path.of(GameLogWriter.fileName(LocalDateTime.now()))
    GameLogWriter(Files.newBufferedWriter(logFile)).use { logWriter ->
        GameEngine(
            player1 = ProbabilityBot(),
            player2 = ProbabilityBot(),
            listener = CompositeGameListener(logWriter, ConsoleWarnings),
        ).play()
    }
}

private object ConsoleWarnings : GameListener {
    override fun onWarning(player: Player, message: String) {
        System.err.println("$player: $message")
    }
}
