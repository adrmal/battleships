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

class GameServiceTest {

    private val boardService = BoardService(InMemoryBoardRepository())
    private val logWriter = StringWriter()
    private val clock = Clock.fixed(Instant.parse("2026-11-19T19:59:48.680Z"), ZoneOffset.UTC)

    @Test
    fun `game ends when all ships of the loser are sunk`() {
        val player1 = player1(TestBot(1))
        val player2 = player2(TestBot(2))

        val result = gameService().playGame(player1, player2)

        assertEquals(GameEndReason.ALL_SHIPS_SUNK, result.reason)
        assertEquals(setOf(player1, player2), setOf(result.winner, result.loser))
        assertTrue(boardService.getBoard(result.loser.ownBoardId).allShipsSunk)
        assertTrue(!boardService.getBoard(result.winner.ownBoardId).allShipsSunk)
    }

    @Test
    fun `players take turns after every valid shot`() {
        val player1 = player1(TestBot(3))
        val player2 = player2(TestBot(4))

        gameService().playGame(player1, player2)

        val shotKinds = loggedMessages().filter { it.startsWith("shot:") || it.startsWith("enemy-shot:") }
            .map { it.substringBefore(":") }
        assertTrue(shotKinds.zipWithNext().all { (previous, next) -> previous != next })
    }

    @Test
    fun `logs game from the perspective of player 1`() {
        val player1 = player1(TestBot(5))
        val player2 = player2(TestBot(6))

        val result = gameService().playGame(player1, player2)

        val messages = loggedMessages()
        val player1Ships = boardService.getBoard(player1.ownBoardId).ships
        val player2Ships = boardService.getBoard(player2.ownBoardId).ships
        val expectedResult = if (result.winner == player1) "win" else "loss"
        val totalShots = messages.count { it.startsWith("shot:") }
        val totalEnemyShots = messages.count { it.startsWith("enemy-shot:") }
        assertEquals(player1Ships.map { shipMessage("place-ship", it) }, messages.take(ALL_SHIP_SIZES.size))
        assertEquals(
            "game-over: result=$expectedResult total-shots=$totalShots enemy-total-shots=$totalEnemyShots",
            messages[messages.size - ALL_SHIP_SIZES.size - 1],
        )
        assertEquals(player2Ships.map { shipMessage("enemy-ship", it) }, messages.takeLast(ALL_SHIP_SIZES.size))
        assertEquals(boardService.getBoard(player2.ownBoardId).shots.size, totalShots)
        assertEquals(boardService.getBoard(player1.ownBoardId).shots.size, totalEnemyShots)
    }

    @Test
    fun `every logged line starts with time of day`() {
        gameService().playGame(player1(TestBot(7)), player2(TestBot(8)))

        assertTrue(logWriter.toString().lines().dropLast(1).all { it.startsWith("19:59:48.680 ") })
    }

    @Test
    fun `passes accepted ships and remaining sizes to the bot`() {
        val bot = TestBot(9)

        gameService().playGame(player1(bot), player2(TestBot(10)))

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
        val player1 = player1(bot)

        gameService().playGame(player1, player2(TestBot(12)))

        assertEquals(boardService.getBoard(player1.opponentBoardId).shots, bot.receivedShotResults)
    }

    @Test
    fun `bot gets another attempt after an invalid shot`() {
        val player1 = player1(TestBot(13, invalidShotsPerTurn = 2))
        val player2 = player2(TestBot(14))

        val result = gameService().playGame(player1, player2)

        assertEquals(GameEndReason.ALL_SHIPS_SUNK, result.reason)
    }

    @Test
    fun `bot loses after three consecutive invalid shots`() {
        val player1 = player1(TestBot(15))
        val player2 = player2(TestBot(16, invalidShotsPerTurn = 3))

        val result = gameService().playGame(player1, player2)

        assertEquals(GameResult(winner = player1, loser = player2, reason = GameEndReason.INVALID_MOVES), result)
    }

    @Test
    fun `bot loses after three consecutive invalid placements`() {
        val player1 = player1(TestBot(17, invalidPlacements = true))
        val player2 = player2(TestBot(18))

        val result = gameService().playGame(player1, player2)

        assertEquals(GameResult(winner = player2, loser = player1, reason = GameEndReason.INVALID_MOVES), result)
        assertEquals(listOf("game-over: result=loss total-shots=0 enemy-total-shots=0"), loggedMessages())
    }

    @Test
    fun `bot that throws an exception makes an invalid move`() {
        val player1 = player1(TestBot(19))
        val player2 = player2(TestBot(20, failingShots = true))

        val result = gameService().playGame(player1, player2)

        assertEquals(GameResult(winner = player1, loser = player2, reason = GameEndReason.INVALID_MOVES), result)
    }

    @Test
    fun `bot loses when a move exceeds the time limit`() {
        val player1 = player1(TestBot(21))
        val player2 = player2(TestBot(22, shotDelay = Duration.ofMillis(500)))

        val result = gameService(moveTimeLimit = Duration.ofMillis(50)).playGame(player1, player2)

        assertEquals(GameResult(winner = player1, loser = player2, reason = GameEndReason.MOVE_TIMEOUT), result)
    }

    @Test
    fun `draws both player orders`() {
        val player1 = player1(TestBot(23))
        val player2 = player2(TestBot(24))

        val orders = (0 until 20).map { seed -> gameService(Random(seed)).drawPlayerOrder(player1, player2) }.toSet()

        assertEquals(setOf(Pair(player1, player2), Pair(player2, player1)), orders)
    }

    private fun gameService(
        random: Random = Random(0),
        moveTimeLimit: Duration = GameService.DEFAULT_MOVE_TIME_LIMIT,
    ): GameService {
        return GameService(boardService, GameLogger(logWriter, clock), random, moveTimeLimit)
    }

    private fun player1(bot: Bot): Player {
        return Player(id = "player-1", ownBoardId = "board-1", opponentBoardId = "board-2", bot = bot)
    }

    private fun player2(bot: Bot): Player {
        return Player(id = "player-2", ownBoardId = "board-2", opponentBoardId = "board-1", bot = bot)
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
}
