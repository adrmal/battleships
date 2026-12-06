package jd.mg.ships.tournament.bot

import jd.mg.ships.tournament.ALL_BOARD_POSITIONS
import jd.mg.ships.tournament.ALL_SHIP_SIZES
import jd.mg.ships.tournament.BoardService
import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult.HIT
import jd.mg.ships.tournament.api.ShotResult.SUNK
import jd.mg.ships.tournament.database.InMemoryBoardRepository
import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BotImplTest {

    private val boardService = BoardService(InMemoryBoardRepository())

    @Test
    fun `places full valid fleet`() {
        repeat(200) { seed ->
            val boardId = "board-$seed"

            placeFleet(BotImpl(Random(seed)), boardId)

            val ships = boardService.getBoard(boardId).ships
            assertEquals(ALL_SHIP_SIZES.sorted(), ships.map { it.size }.sorted())
        }
    }

    @Test
    fun `completes fleet started with ships it did not plan`() {
        val initialShips = listOf(
            ShipPlacement(5, Position(0, 0), HORIZONTAL),
            ShipPlacement(4, Position(9, 0), VERTICAL),
            ShipPlacement(2, Position(4, 4), VERTICAL),
        )
        initialShips.forEach { boardService.placeShip(it, BOARD_ID) }

        placeFleet(BotImpl(Random(1)), BOARD_ID)

        assertTrue(boardService.getBoard(BOARD_ID).allShipsPlaced)
    }

    @Test
    fun `returns placement of one of remaining sizes`() {
        val bot = BotImpl(Random(3))

        val ship = bot.placeShip(emptyList(), listOf(3, 2))

        assertTrue(ship.size in listOf(3, 2))
    }

    @Test
    fun `chooses only available positions`() {
        val bot = BotImpl(Random(5))
        val available = listOf(Position(3, 3), Position(7, 1), Position(0, 9))

        val position = bot.chooseShot(available)

        assertTrue(position in available)
    }

    @Test
    fun `shoots next to a hit`() {
        val bot = BotImpl(Random(7))
        bot.onShotResult(Shot(Position(5, 5), HIT))

        val position = bot.chooseShot(ALL_BOARD_POSITIONS - Position(5, 5))

        assertTrue(position in setOf(Position(4, 5), Position(6, 5), Position(5, 4), Position(5, 6)))
    }

    @Test
    fun `continues along the line of hits`() {
        val bot = BotImpl(Random(11))
        bot.onShotResult(Shot(Position(4, 5), HIT))
        bot.onShotResult(Shot(Position(5, 5), HIT))

        val position = bot.chooseShot(ALL_BOARD_POSITIONS - Position(4, 5) - Position(5, 5))

        assertTrue(position in setOf(Position(3, 5), Position(6, 5)))
    }

    @Test
    fun `does not shoot next to a sunk ship while other positions are left`() {
        val bot = BotImpl(Random(13))
        val sunkShip = ShipPlacement(2, Position(0, 0), HORIZONTAL)
        bot.onShotResult(Shot(Position(0, 0), HIT))
        bot.onShotResult(Shot(Position(1, 0), SUNK, sunkShip))
        val neighbours = setOf(Position(2, 0), Position(0, 1), Position(1, 1))

        val available = ALL_BOARD_POSITIONS - Position(0, 0) - Position(1, 0)
        val positions = (1..50).map { bot.chooseShot(available) }

        assertTrue(positions.none { it in neighbours })
    }

    @Test
    fun `shoots known empty position when nothing else is left`() {
        val bot = BotImpl(Random(17))
        bot.onShotResult(Shot(Position(1, 0), SUNK, ShipPlacement(2, Position(0, 0), HORIZONTAL)))

        val position = bot.chooseShot(listOf(Position(2, 0)))

        assertEquals(Position(2, 0), position)
    }

    @Test
    fun `sinks whole fleet without invalid shots`() {
        val shotCounts = (0 until 100).map { seed ->
            playAgainstRandomFleet(BotImpl(Random(seed)), Random(1_000 + seed), "board-$seed")
        }

        assertTrue(shotCounts.all { it <= ALL_BOARD_POSITIONS.size })
        assertTrue(shotCounts.average() < 60.0, "average shots: ${shotCounts.average()}")
    }

    @Test
    fun `every move takes less than the tournament time limit`() {
        val bot = BotImpl(Random(23))
        placeFleet(BotImpl(Random(29)), BOARD_ID)
        var longestMoveNanos = 0L

        while (!boardService.getBoard(BOARD_ID).allShipsSunk) {
            val start = System.nanoTime()
            val position = bot.chooseShot(boardService.getBoard(BOARD_ID).availablePositions)
            longestMoveNanos = maxOf(longestMoveNanos, System.nanoTime() - start)
            bot.onShotResult(boardService.shoot(position, BOARD_ID))
        }

        assertTrue(longestMoveNanos < 100_000_000L, "longest move: ${longestMoveNanos / 1_000_000} ms")
    }

    private fun placeFleet(bot: BotImpl, boardId: String) {
        while (!boardService.getBoard(boardId).allShipsPlaced) {
            val ships = boardService.getBoard(boardId).ships
            val remainingSizes = ALL_SHIP_SIZES.toMutableList()
            ships.forEach { remainingSizes.remove(it.size) }
            boardService.placeShip(bot.placeShip(ships, remainingSizes), boardId)
        }
    }

    private fun playAgainstRandomFleet(bot: BotImpl, fleetRandom: Random, boardId: String): Int {
        placeFleet(BotImpl(fleetRandom), boardId)
        var shots = 0
        while (!boardService.getBoard(boardId).allShipsSunk) {
            val position = bot.chooseShot(boardService.getBoard(boardId).availablePositions)
            bot.onShotResult(boardService.shoot(position, boardId))
            shots++
        }
        return shots
    }

    private companion object {
        const val BOARD_ID = "board"
    }
}
