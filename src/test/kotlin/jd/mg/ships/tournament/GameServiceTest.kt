package jd.mg.ships.tournament

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.bot.BotImpl
import jd.mg.ships.tournament.database.InMemoryBoardRepository
import java.io.StringWriter
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class GameServiceTest {

    private val boardService = BoardService(InMemoryBoardRepository())
    private val logWriter = StringWriter()
    private val clock = Clock.fixed(Instant.parse("2026-11-19T19:59:48.680Z"), ZoneOffset.UTC)

    @Test
    fun `game ends when all ships of the loser are sunk`() {
        val result = play(TestBot(1), TestBot(2))

        assertEquals(GameEndReason.ALL_SHIPS_SUNK, result.reason)
        assertEquals(setOf(PLAYER_1, PLAYER_2), setOf(result.winner, result.loser))
        assertTrue(boardService.getBoard(result.loser.ownBoardId).allShipsSunk)
        assertTrue(!boardService.getBoard(result.winner.ownBoardId).allShipsSunk)
    }

    @Test
    fun `players take turns after every valid shot`() {
        play(TestBot(3), TestBot(4))

        val shotKinds = loggedMessages().filter { it.startsWith("shot:") || it.startsWith("enemy-shot:") }
            .map { it.substringBefore(":") }
        assertTrue(shotKinds.zipWithNext().all { (previous, next) -> previous != next })
    }

    @Test
    fun `logs game from the perspective of player 1`() {
        val result = play(TestBot(5), TestBot(6))

        val messages = loggedMessages()
        val player1Ships = boardService.getBoard(PLAYER_1.ownBoardId).ships
        val player2Ships = boardService.getBoard(PLAYER_2.ownBoardId).ships
        val expectedResult = if (result.winner == PLAYER_1) "win" else "loss"
        val totalShots = messages.count { it.startsWith("shot:") }
        val totalEnemyShots = messages.count { it.startsWith("enemy-shot:") }
        assertEquals(player1Ships.map { shipMessage("place-ship", it) }, messages.take(ALL_SHIP_SIZES.size))
        assertEquals(
            "game-over: result=$expectedResult total-shots=$totalShots enemy-total-shots=$totalEnemyShots",
            messages[messages.size - ALL_SHIP_SIZES.size - 1],
        )
        assertEquals(player2Ships.map { shipMessage("enemy-ship", it) }, messages.takeLast(ALL_SHIP_SIZES.size))
        assertEquals(boardService.getBoard(PLAYER_2.ownBoardId).shots.size, totalShots)
        assertEquals(boardService.getBoard(PLAYER_1.ownBoardId).shots.size, totalEnemyShots)
    }

    @Test
    fun `every logged line starts with time of day`() {
        play(TestBot(7), TestBot(8))

        assertTrue(logWriter.toString().lines().dropLast(1).all { it.startsWith("19:59:48.680 ") })
    }

    @Test
    fun `passes accepted ships and remaining sizes to the bot`() {
        val bot = TestBot(9)

        play(bot, TestBot(10))

        val expectedRemainingSizes = ALL_SHIP_SIZES.indices.map { placedCount ->
            val remainingSizes = ALL_SHIP_SIZES.toMutableList()
            bot.placedShips.take(placedCount).forEach { remainingSizes.remove(it.size) }
            remainingSizes.sorted()
        }
        assertEquals(expectedRemainingSizes, bot.receivedRemainingSizes.map { it.sorted() })
        assertEquals(ALL_SHIP_SIZES.indices.map { bot.placedShips.take(it) }, bot.receivedOwnFleets)
    }

    @Test
    fun `notifies bot only about its own valid shots`() {
        val bot = TestBot(11, invalidShotsPerTurn = 2)

        play(bot, TestBot(12))

        assertEquals(boardService.getBoard(PLAYER_1.opponentBoardId).shots, bot.receivedShotResults)
    }

    @Test
    fun `bot gets another attempt after an invalid shot`() {
        val result = play(TestBot(13, invalidShotsPerTurn = 2), TestBot(14))

        assertEquals(GameEndReason.ALL_SHIPS_SUNK, result.reason)
    }

    @Test
    fun `bot loses after three consecutive invalid shots`() {
        val result = play(TestBot(15), TestBot(16, invalidShotsPerTurn = 3))

        assertEquals(GameResult(winner = PLAYER_1, loser = PLAYER_2, reason = GameEndReason.INVALID_MOVES), result)
    }

    @Test
    fun `bot loses after three consecutive invalid placements`() {
        val result = play(TestBot(17, invalidPlacements = true), TestBot(18))

        assertEquals(GameResult(winner = PLAYER_2, loser = PLAYER_1, reason = GameEndReason.INVALID_MOVES), result)
        assertEquals(listOf("game-over: result=loss total-shots=0 enemy-total-shots=0"), loggedMessages())
    }

    @Test
    fun `bot that throws an exception makes an invalid move`() {
        val result = play(TestBot(19), TestBot(20, failingShots = true))

        assertEquals(GameResult(winner = PLAYER_1, loser = PLAYER_2, reason = GameEndReason.INVALID_MOVES), result)
    }

    @Test
    fun `bot loses when a move exceeds the time limit`() {
        val result = play(TestBot(21), TestBot(22, shotDelay = Duration.ofMillis(500)), gameService(moveTimeLimit = Duration.ofMillis(50)))

        assertEquals(GameResult(winner = PLAYER_1, loser = PLAYER_2, reason = GameEndReason.MOVE_TIMEOUT), result)
    }

    @Test
    fun `rejects game of players with the same id`() {
        assertThrows<IllegalArgumentException> {
            gameService().playGame(PLAYER_1 to TestBot(25), PLAYER_1.copy(ownBoardId = "board-3") to TestBot(26))
        }
    }

    private fun gameService(
        random: Random = Random(0),
        moveTimeLimit: Duration = GameService.DEFAULT_MOVE_TIME_LIMIT,
    ): GameService {
        return GameService(boardService, GameLogger(logWriter, clock), random, moveTimeLimit)
    }

    private fun play(bot1: Bot, bot2: Bot, gameService: GameService = gameService()): GameResult {
        return gameService.playGame(PLAYER_1 to bot1, PLAYER_2 to bot2)
    }

    private fun loggedMessages(): List<String> {
        return logWriter.toString().lines().dropLast(1).map { it.substringAfter(" ") }
    }

    private fun shipMessage(kind: String, ship: ShipPlacement): String {
        return "$kind: size=${ship.size} pos=(${ship.position.x},${ship.position.y}) dir=${ship.direction.name.lowercase()}"
    }

    private class TestBot(
        seed: Int,
        private val invalidShotsPerTurn: Int = 0,
        private val invalidPlacements: Boolean = false,
        private val failingShots: Boolean = false,
        private val shotDelay: Duration = Duration.ZERO,
    ) : Bot {

        private val delegate = BotImpl(Random(seed))
        private var invalidShotsInTurn = 0

        val receivedOwnFleets = mutableListOf<List<ShipPlacement>>()
        val receivedRemainingSizes = mutableListOf<List<Int>>()
        val placedShips = mutableListOf<ShipPlacement>()
        val receivedShotResults = mutableListOf<Shot>()

        override fun placeShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement {
            if (invalidPlacements) {
                return ShipPlacement(6, Position(0, 0), HORIZONTAL)
            }
            receivedOwnFleets.add(ownFleet)
            receivedRemainingSizes.add(remainingShipSizes)
            val ship = delegate.placeShip(ownFleet, remainingShipSizes)
            placedShips.add(ship)
            return ship
        }

        override fun chooseShot(availablePositions: List<Position>): Position {
            if (failingShots) {
                throw IllegalStateException("Bot failure")
            }
            Thread.sleep(shotDelay)
            if (invalidShotsInTurn < invalidShotsPerTurn) {
                invalidShotsInTurn++
                return Position(-1, -1)
            }
            invalidShotsInTurn = 0
            return delegate.chooseShot(availablePositions)
        }

        override fun onShotResult(shot: Shot) {
            receivedShotResults.add(shot)
            delegate.onShotResult(shot)
        }
    }

    private companion object {
        val PLAYER_1 = Player(id = "player-1", ownBoardId = "board-1", opponentBoardId = "board-2")
        val PLAYER_2 = Player(id = "player-2", ownBoardId = "board-2", opponentBoardId = "board-1")
    }
}
