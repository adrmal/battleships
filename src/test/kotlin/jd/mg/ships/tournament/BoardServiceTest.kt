package jd.mg.ships.tournament

import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult.HIT
import jd.mg.ships.tournament.api.ShotResult.MISS
import jd.mg.ships.tournament.api.ShotResult.SUNK
import jd.mg.ships.tournament.database.InMemoryBoardRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class BoardServiceTest {

    private val boardRepository = InMemoryBoardRepository()
    private val boardService = BoardService(boardRepository)

    @Test
    fun `getBoard creates and saves empty board when it does not exist`() {
        val board = boardService.getBoard(BOARD_ID)

        assertEquals(Board(id = BOARD_ID, ships = emptyList(), shots = emptyList()), board)
        assertEquals(board, boardRepository.findById(BOARD_ID))
    }

    @Test
    fun `getBoard returns existing board`() {
        val existing = Board(id = BOARD_ID, ships = listOf(FULL_FLEET.first()), shots = emptyList())
        boardRepository.save(existing)

        assertEquals(existing, boardService.getBoard(BOARD_ID))
    }

    @Test
    fun `placeShip adds ship to the board`() {
        val ship = ShipPlacement(4, Position(0, 0), HORIZONTAL)

        boardService.placeShip(ship, BOARD_ID)

        assertEquals(listOf(ship), boardService.getBoard(BOARD_ID).ships)
    }

    @Test
    fun `placeShip accepts full fleet`() {
        FULL_FLEET.forEach { boardService.placeShip(it, BOARD_ID) }

        val board = boardService.getBoard(BOARD_ID)
        assertEquals(FULL_FLEET, board.ships)
        assertTrue(board.allShipsPlaced)
    }

    @Test
    fun `placeShip does not affect other boards`() {
        boardService.placeShip(ShipPlacement(4, Position(0, 0), HORIZONTAL), BOARD_ID)

        assertEquals(emptyList<ShipPlacement>(), boardService.getBoard("other").ships)
    }

    @Test
    fun `placeShip rejects ship when fleet is complete`() {
        placeFullFleet()

        assertThrows<InvalidPlacementException> {
            boardService.placeShip(ShipPlacement(2, Position(0, 0), HORIZONTAL), BOARD_ID)
        }
    }

    @Test
    fun `placeShip rejects size not in the fleet`() {
        assertThrows<InvalidPlacementException> {
            boardService.placeShip(ShipPlacement(6, Position(0, 0), HORIZONTAL), BOARD_ID)
        }
        assertThrows<InvalidPlacementException> {
            boardService.placeShip(ShipPlacement(1, Position(0, 0), HORIZONTAL), BOARD_ID)
        }
    }

    @Test
    fun `placeShip rejects size that has already been fully placed`() {
        boardService.placeShip(ShipPlacement(5, Position(0, 0), HORIZONTAL), BOARD_ID)

        assertThrows<InvalidPlacementException> {
            boardService.placeShip(ShipPlacement(5, Position(0, 5), HORIZONTAL), BOARD_ID)
        }
    }

    @Test
    fun `placeShip rejects ship that does not fit on the board`() {
        assertThrows<InvalidPlacementException> {
            boardService.placeShip(ShipPlacement(5, Position(6, 0), HORIZONTAL), BOARD_ID)
        }
        assertThrows<InvalidPlacementException> {
            boardService.placeShip(ShipPlacement(5, Position(0, 6), VERTICAL), BOARD_ID)
        }
        assertThrows<InvalidPlacementException> {
            boardService.placeShip(ShipPlacement(2, Position(-1, 0), HORIZONTAL), BOARD_ID)
        }
        assertThrows<InvalidPlacementException> {
            boardService.placeShip(ShipPlacement(2, Position(0, -1), VERTICAL), BOARD_ID)
        }
    }

    @Test
    fun `placeShip accepts ship at the board edge`() {
        boardService.placeShip(ShipPlacement(5, Position(5, 9), HORIZONTAL), BOARD_ID)
        boardService.placeShip(ShipPlacement(4, Position(9, 0), VERTICAL), BOARD_ID)

        assertEquals(2, boardService.getBoard(BOARD_ID).ships.size)
    }

    @Test
    fun `placeShip rejects overlapping ship`() {
        boardService.placeShip(ShipPlacement(3, Position(2, 2), HORIZONTAL), BOARD_ID)

        assertThrows<InvalidPlacementException> {
            boardService.placeShip(ShipPlacement(2, Position(3, 1), VERTICAL), BOARD_ID)
        }
    }

    @Test
    fun `placeShip rejects ship sharing an edge with another ship`() {
        boardService.placeShip(ShipPlacement(3, Position(2, 2), HORIZONTAL), BOARD_ID)

        assertThrows<InvalidPlacementException> {
            boardService.placeShip(ShipPlacement(2, Position(5, 2), HORIZONTAL), BOARD_ID)
        }
        assertThrows<InvalidPlacementException> {
            boardService.placeShip(ShipPlacement(2, Position(0, 2), HORIZONTAL), BOARD_ID)
        }
        assertThrows<InvalidPlacementException> {
            boardService.placeShip(ShipPlacement(2, Position(2, 3), HORIZONTAL), BOARD_ID)
        }
        assertThrows<InvalidPlacementException> {
            boardService.placeShip(ShipPlacement(2, Position(4, 0), VERTICAL), BOARD_ID)
        }
    }

    @Test
    fun `placeShip accepts ship touching another ship only by corner`() {
        boardService.placeShip(ShipPlacement(3, Position(2, 2), HORIZONTAL), BOARD_ID)

        boardService.placeShip(ShipPlacement(2, Position(5, 3), HORIZONTAL), BOARD_ID)
        boardService.placeShip(ShipPlacement(2, Position(1, 0), VERTICAL), BOARD_ID)

        assertEquals(3, boardService.getBoard(BOARD_ID).ships.size)
    }

    @Test
    fun `rejected placement does not change the board`() {
        boardService.placeShip(ShipPlacement(3, Position(2, 2), HORIZONTAL), BOARD_ID)
        val before = boardService.getBoard(BOARD_ID)

        assertThrows<InvalidPlacementException> {
            boardService.placeShip(ShipPlacement(2, Position(3, 2), VERTICAL), BOARD_ID)
        }

        assertEquals(before, boardService.getBoard(BOARD_ID))
    }

    @Test
    fun `shoot rejects shot before all ships are placed`() {
        boardService.placeShip(ShipPlacement(5, Position(0, 0), HORIZONTAL), BOARD_ID)

        assertThrows<InvalidShotException> { boardService.shoot(Position(9, 9), BOARD_ID) }
    }

    @Test
    fun `shoot rejects position outside the board`() {
        placeFullFleet()

        assertThrows<InvalidShotException> { boardService.shoot(Position(10, 0), BOARD_ID) }
        assertThrows<InvalidShotException> { boardService.shoot(Position(0, 10), BOARD_ID) }
        assertThrows<InvalidShotException> { boardService.shoot(Position(-1, 0), BOARD_ID) }
        assertThrows<InvalidShotException> { boardService.shoot(Position(0, -1), BOARD_ID) }
    }

    @Test
    fun `shoot rejects position that has already been shot`() {
        placeFullFleet()
        boardService.shoot(Position(0, 0), BOARD_ID)

        assertThrows<InvalidShotException> { boardService.shoot(Position(0, 0), BOARD_ID) }
    }

    @Test
    fun `shoot rejects already shot position of a hit ship`() {
        placeFullFleet()
        boardService.shoot(Position(9, 3), BOARD_ID)

        assertThrows<InvalidShotException> { boardService.shoot(Position(9, 3), BOARD_ID) }
    }

    @Test
    fun `shoot returns miss for empty position`() {
        placeFullFleet()

        assertEquals(Shot(Position(0, 0), MISS), boardService.shoot(Position(0, 0), BOARD_ID))
    }

    @Test
    fun `shoot returns hit for ship that is not sunk yet`() {
        placeFullFleet()

        assertEquals(Shot(Position(9, 0), HIT), boardService.shoot(Position(9, 0), BOARD_ID))
    }

    @Test
    fun `shoot returns sunk with ship placement when last ship position is hit`() {
        placeFullFleet()
        val ship = ShipPlacement(2, Position(9, 0), VERTICAL)

        boardService.shoot(Position(9, 1), BOARD_ID)
        val shot = boardService.shoot(Position(9, 0), BOARD_ID)

        assertEquals(Shot(Position(9, 0), SUNK, ship), shot)
    }

    @Test
    fun `shoot sinks horizontal ship regardless of shot order`() {
        placeFullFleet()
        val ship = ShipPlacement(3, Position(5, 2), HORIZONTAL)

        assertEquals(HIT, boardService.shoot(Position(6, 2), BOARD_ID).result)
        assertEquals(HIT, boardService.shoot(Position(7, 2), BOARD_ID).result)
        assertEquals(Shot(Position(5, 2), SUNK, ship), boardService.shoot(Position(5, 2), BOARD_ID))
    }

    @Test
    fun `hits on neighbouring ship do not sink another ship`() {
        placeFullFleet()

        boardService.shoot(Position(4, 5), BOARD_ID)
        boardService.shoot(Position(5, 5), BOARD_ID)
        boardService.shoot(Position(6, 5), BOARD_ID)

        assertEquals(HIT, boardService.shoot(Position(3, 6), BOARD_ID).result)
    }

    @Test
    fun `shoot saves shots on the board`() {
        placeFullFleet()

        val miss = boardService.shoot(Position(0, 0), BOARD_ID)
        val hit = boardService.shoot(Position(9, 0), BOARD_ID)

        val board = boardService.getBoard(BOARD_ID)
        assertEquals(listOf(miss, hit), board.shots)
        assertFalse(Position(0, 0) in board.availablePositions)
        assertFalse(Position(9, 0) in board.availablePositions)
        assertEquals(98, board.availablePositions.size)
    }

    @Test
    fun `rejected shot does not change the board`() {
        placeFullFleet()
        boardService.shoot(Position(0, 0), BOARD_ID)
        val before = boardService.getBoard(BOARD_ID)

        assertThrows<InvalidShotException> { boardService.shoot(Position(0, 0), BOARD_ID) }

        assertEquals(before, boardService.getBoard(BOARD_ID))
    }

    @Test
    fun `all ships are sunk after shooting every ship position`() {
        placeFullFleet()
        val shipPositions = FULL_FLEET.flatMap { it.positions() }

        val shots = shipPositions.map { boardService.shoot(it, BOARD_ID) }

        assertEquals(FULL_FLEET.toSet(), shots.mapNotNull { it.sunkShip }.toSet())
        assertEquals(FULL_FLEET.size, shots.count { it.result == SUNK })
        assertTrue(boardService.getBoard(BOARD_ID).allShipsSunk)
    }

    @Test
    fun `not all ships are sunk while one ship position is left`() {
        placeFullFleet()
        val shipPositions = FULL_FLEET.flatMap { it.positions() }

        shipPositions.dropLast(1).forEach { boardService.shoot(it, BOARD_ID) }

        assertFalse(boardService.getBoard(BOARD_ID).allShipsSunk)
    }

    @Test
    fun `invalid placement and invalid shot are invalid moves`() {
        assertThrows<InvalidMoveException> {
            boardService.placeShip(ShipPlacement(6, Position(0, 0), HORIZONTAL), BOARD_ID)
        }
        assertThrows<InvalidMoveException> { boardService.shoot(Position(0, 0), BOARD_ID) }
    }

    private fun placeFullFleet() {
        FULL_FLEET.forEach { boardService.placeShip(it, BOARD_ID) }
    }

    private fun ShipPlacement.positions(): List<Position> {
        return (0 until size).map { offset ->
            if (direction == HORIZONTAL) Position(position.x + offset, position.y) else Position(position.x, position.y + offset)
        }
    }

    private companion object {
        const val BOARD_ID = "board-1"

        val FULL_FLEET = listOf(
            ShipPlacement(5, Position(9, 3), VERTICAL),
            ShipPlacement(4, Position(0, 6), HORIZONTAL),
            ShipPlacement(4, Position(4, 5), HORIZONTAL),
            ShipPlacement(3, Position(2, 0), HORIZONTAL),
            ShipPlacement(3, Position(5, 2), HORIZONTAL),
            ShipPlacement(3, Position(3, 8), HORIZONTAL),
            ShipPlacement(2, Position(6, 9), HORIZONTAL),
            ShipPlacement(2, Position(3, 3), HORIZONTAL),
            ShipPlacement(2, Position(1, 2), VERTICAL),
            ShipPlacement(2, Position(9, 0), VERTICAL),
        )
    }
}
