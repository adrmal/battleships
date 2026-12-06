package jd.mg.ships.tournament.bot

import jd.mg.ships.tournament.ALL_SHIP_SIZES
import jd.mg.ships.tournament.BoardService
import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.database.InMemoryBoardRepository
import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FleetPlannerTest {

    private val boardService = BoardService(InMemoryBoardRepository())

    @Test
    fun `plans full fleet accepted by the game rules`() {
        repeat(200) { seed ->
            val boardId = "board-$seed"

            placeFleet(FleetPlanner(Random(seed)), boardId)

            val ships = boardService.getBoard(boardId).ships
            assertEquals(ALL_SHIP_SIZES.sorted(), ships.map { it.size }.sorted())
        }
    }

    @Test
    fun `returns ship of one of remaining sizes`() {
        val fleetPlanner = FleetPlanner(Random(1))

        val ship = fleetPlanner.nextShip(emptyList(), listOf(3, 2))

        assertTrue(ship.size in listOf(3, 2))
    }

    @Test
    fun `returns the same ship when asked again with the same fleet`() {
        val fleetPlanner = FleetPlanner(Random(2))

        val first = fleetPlanner.nextShip(emptyList(), ALL_SHIP_SIZES)
        val second = fleetPlanner.nextShip(emptyList(), ALL_SHIP_SIZES)

        assertEquals(first, second)
    }

    @Test
    fun `returns next ships from the same plan`() {
        val fleetPlanner = FleetPlanner(Random(3))
        val ownFleet = mutableListOf<ShipPlacement>()
        val remainingSizes = ALL_SHIP_SIZES.toMutableList()

        repeat(ALL_SHIP_SIZES.size) {
            val ship = fleetPlanner.nextShip(ownFleet.toList(), remainingSizes.toList())
            ownFleet.add(ship)
            remainingSizes.remove(ship.size)
        }

        assertEquals(ALL_SHIP_SIZES.sorted(), ownFleet.map { it.size }.sorted())
        assertEquals(ownFleet.size, ownFleet.toSet().size)
    }

    @Test
    fun `completes fleet started with ships it did not plan`() {
        val initialShips = listOf(
            ShipPlacement(5, Position(0, 0), HORIZONTAL),
            ShipPlacement(4, Position(9, 0), VERTICAL),
            ShipPlacement(2, Position(4, 4), VERTICAL),
        )
        initialShips.forEach { boardService.placeShip(it, BOARD_ID) }

        placeFleet(FleetPlanner(Random(4)), BOARD_ID)

        assertTrue(boardService.getBoard(BOARD_ID).allShipsPlaced)
    }

    @Test
    fun `replans when a planned ship was replaced by another one`() {
        val fleetPlanner = FleetPlanner(Random(5))
        val plannedShip = fleetPlanner.nextShip(emptyList(), ALL_SHIP_SIZES)
        val otherShip = if (plannedShip == ShipPlacement(5, Position(0, 0), HORIZONTAL)) {
            ShipPlacement(5, Position(0, 9), HORIZONTAL)
        } else {
            ShipPlacement(5, Position(0, 0), HORIZONTAL)
        }
        boardService.placeShip(otherShip, BOARD_ID)

        placeFleet(fleetPlanner, BOARD_ID)

        assertTrue(boardService.getBoard(BOARD_ID).allShipsPlaced)
        assertTrue(otherShip in boardService.getBoard(BOARD_ID).ships)
    }

    @Test
    fun `plans the same fleet for the same seed`() {
        placeFleet(FleetPlanner(Random(6)), "first")
        placeFleet(FleetPlanner(Random(6)), "second")

        assertEquals(boardService.getBoard("first").ships, boardService.getBoard("second").ships)
    }

    @Test
    fun `plans different fleets for different seeds`() {
        placeFleet(FleetPlanner(Random(7)), "first")
        placeFleet(FleetPlanner(Random(8)), "second")

        assertNotEquals(boardService.getBoard("first").ships.toSet(), boardService.getBoard("second").ships.toSet())
    }

    @Test
    fun `returns valid ship quickly when the remaining ships cannot all fit`() {
        val fleetPlanner = FleetPlanner(Random(9))
        val impossibleSizes = List(10) { 5 }

        val start = System.nanoTime()
        val ship = fleetPlanner.nextShip(emptyList(), impossibleSizes)
        val elapsedMillis = (System.nanoTime() - start) / 1_000_000

        assertEquals(5, ship.size)
        assertTrue(ship.cells().all { it.isOnBoard() })
        assertTrue(elapsedMillis < 500, "planning took $elapsedMillis ms")
    }

    @Test
    fun `returns ship that does not touch existing ships when the remaining ships cannot all fit`() {
        val fleetPlanner = FleetPlanner(Random(10))
        val existingShip = ShipPlacement(5, Position(0, 0), HORIZONTAL)
        val blockedCells = existingShip.cells().flatMap { listOf(it) + it.edgeNeighbours() }.toSet()

        val ship = fleetPlanner.nextShip(listOf(existingShip), List(9) { 5 })

        assertEquals(5, ship.size)
        assertTrue(ship.cells().all { it.isOnBoard() && it !in blockedCells })
    }

    private fun placeFleet(fleetPlanner: FleetPlanner, boardId: String) {
        while (!boardService.getBoard(boardId).allShipsPlaced) {
            val ships = boardService.getBoard(boardId).ships
            val remainingSizes = ALL_SHIP_SIZES.toMutableList()
            ships.forEach { remainingSizes.remove(it.size) }
            boardService.placeShip(fleetPlanner.nextShip(ships, remainingSizes), boardId)
        }
    }

    private companion object {
        const val BOARD_ID = "board"
    }
}
