package jd.mg.ships.tournament

import jd.mg.ships.tournament.bot.ProbabilityBot
import jd.mg.ships.tournament.game.Game
import jd.mg.ships.tournament.game.GameLogger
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