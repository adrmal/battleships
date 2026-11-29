package jd.mg.ships

import jd.mg.ships.bot.ProbabilityBot
import jd.mg.ships.game.Game
import jd.mg.ships.game.GameLogger
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDateTime

fun main() {
    buildGameLogger().use { gameLogger ->
        val game = Game(
            player1 = ProbabilityBot(),
            player2 = ProbabilityBot(),
            gameLogger = gameLogger,
        )
        game.play()
    }
}

private fun buildGameLogger(): GameLogger {
    val logFilePath = Path.of(GameLogger.fileName(LocalDateTime.now()))
    val logFile = Files.newBufferedWriter(logFilePath)
    return GameLogger(logFile)
}
