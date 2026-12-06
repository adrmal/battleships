package jd.mg.ships.tournament.main

import jd.mg.ships.tournament.BoardService
import jd.mg.ships.tournament.GameLogger
import jd.mg.ships.tournament.GameService
import jd.mg.ships.tournament.Player
import jd.mg.ships.tournament.bot.BotImpl
import jd.mg.ships.tournament.database.InMemoryBoardRepository
import java.io.File
import java.time.Clock
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.random.Random

private val LOG_FILE_TIMESTAMP_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

fun main() {
    val clock = Clock.systemDefaultZone()
    val logFile = File("ships-game-${LocalDateTime.now(clock).format(LOG_FILE_TIMESTAMP_FORMATTER)}.log")

    logFile.bufferedWriter().use { writer ->
        val gameService = GameService(
            boardService = BoardService(InMemoryBoardRepository()),
            gameLogger = GameLogger(writer, clock),
            random = Random.Default,
        )
        val player1 = Player(id = "player-1", ownBoardId = "board-1", opponentBoardId = "board-2", bot = BotImpl())
        val player2 = Player(id = "player-2", ownBoardId = "board-2", opponentBoardId = "board-1", bot = BotImpl())

        gameService.playGame(player1, player2)
    }
}
