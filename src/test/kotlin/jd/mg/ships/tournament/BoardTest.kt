package jd.mg.ships.tournament

import jd.mg.ships.tournament.api.Direction.*
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class BoardTest {

    @Test
    fun `new board has no ships and expects the whole fleet`() {
        val board = Board()

        assertEquals(emptyList<ShipPlacement>(), board.placements)
        assertEquals(ALL_SHIP_SIZES, board.remainingShipSizes)
        assertFalse(board.isFleetComplete)
    }

    @Test
    fun `placing a ship adds it to the board and removes its size from remaining sizes`() {
        val board = Board()
        val ship = ShipPlacement(4, Position(0, 0), HORIZONTAL)

        board.placeShip(ship)

        assertEquals(listOf(ship), board.placements)
        assertEquals(listOf(5, 4, 3, 3, 3, 2, 2, 2, 2), board.remainingShipSizes)
    }

    @Test
    fun `fleet is complete after placing all ships`() {
        val board = Board()

        FULL_FLEET.forEach { board.placeShip(it) }

        assertTrue(board.isFleetComplete)
        assertEquals(emptyList<Int>(), board.remainingShipSizes)
        assertEquals(FULL_FLEET, board.placements)
    }

    @Test
    fun `valid placement has no error`() {
        val board = Board()

        assertNull(board.placementError(ShipPlacement(5, Position(0, 0), HORIZONTAL)))
        assertNull(board.placementError(ShipPlacement(5, Position(9, 5), VERTICAL)))
    }

    @Test
    fun `ship of a size not in the fleet is rejected`() {
        val board = Board()

        assertNotNull(board.placementError(ShipPlacement(6, Position(0, 0), HORIZONTAL)))
        assertNotNull(board.placementError(ShipPlacement(1, Position(0, 0), HORIZONTAL)))
    }

    @Test
    fun `ship of a size already fully placed is rejected`() {
        val board = Board()
        board.placeShip(ShipPlacement(5, Position(0, 0), HORIZONTAL))

        assertNotNull(board.placementError(ShipPlacement(5, Position(0, 5), HORIZONTAL)))
    }

    @Test
    fun `ship sticking out of the board is rejected`() {
        val board = Board()

        assertNotNull(board.placementError(ShipPlacement(5, Position(6, 0), HORIZONTAL)))
        assertNotNull(board.placementError(ShipPlacement(5, Position(0, 6), VERTICAL)))
        assertNotNull(board.placementError(ShipPlacement(2, Position(-1, 0), HORIZONTAL)))
    }

    @Test
    fun `overlapping ships are rejected`() {
        val board = Board()
        board.placeShip(ShipPlacement(5, Position(0, 0), HORIZONTAL))

        assertNotNull(board.placementError(ShipPlacement(4, Position(2, 0), VERTICAL)))
    }

    @Test
    fun `ships sharing an edge side by side are rejected`() {
        val board = Board()
        board.placeShip(ShipPlacement(5, Position(0, 0), HORIZONTAL))

        assertNotNull(board.placementError(ShipPlacement(4, Position(0, 1), HORIZONTAL)))
    }

    @Test
    fun `ships sharing an edge end to end are rejected`() {
        val board = Board()
        board.placeShip(ShipPlacement(5, Position(0, 0), HORIZONTAL))

        assertNotNull(board.placementError(ShipPlacement(4, Position(5, 0), HORIZONTAL)))
    }

    @Test
    fun `ships touching only by corners are allowed`() {
        val board = Board()
        board.placeShip(ShipPlacement(5, Position(0, 0), HORIZONTAL))

        assertNull(board.placementError(ShipPlacement(4, Position(5, 1), HORIZONTAL)))
    }

    @Test
    fun `placing an invalid ship throws and leaves the board unchanged`() {
        val board = Board()
        board.placeShip(ShipPlacement(5, Position(0, 0), HORIZONTAL))

        assertThrows<IllegalArgumentException> { board.placeShip(ShipPlacement(4, Position(0, 1), HORIZONTAL)) }

        assertEquals(listOf(ShipPlacement(5, Position(0, 0), HORIZONTAL)), board.placements)
        assertEquals(listOf(4, 4, 3, 3, 3, 2, 2, 2, 2), board.remainingShipSizes)
    }

    @Test
    fun `shot at an empty cell is a miss`() {
        val board = boardWithFullFleet()

        assertEquals(Shot(Position(9, 9), MISS), board.shoot(Position(9, 9)))
    }

    @Test
    fun `shot at a ship that is not sunk yet is a hit`() {
        val board = boardWithFullFleet()

        assertEquals(Shot(Position(1, 0), HIT), board.shoot(Position(1, 0)))
    }

    @Test
    fun `hitting the last cell of a ship sinks it and reveals its placement`() {
        val board = boardWithFullFleet()
        val ship = ShipPlacement(2, Position(0, 6), HORIZONTAL)

        board.shoot(Position(0, 6))
        val shot = board.shoot(Position(1, 6))

        assertEquals(Shot(Position(1, 6), SUNK, ship), shot)
    }

    @Test
    fun `all ships are sunk only after every cell of every ship is hit`() {
        val board = boardWithFullFleet()
        val shipCells = FULL_FLEET.flatMap { it.cells() }

        shipCells.dropLast(1).forEach { board.shoot(it) }
        assertFalse(board.allShipsSunk)

        board.shoot(shipCells.last())
        assertTrue(board.allShipsSunk)
    }

    @Test
    fun `missed shots do not sink anything`() {
        val board = boardWithFullFleet()
        val shipCells = FULL_FLEET.flatMap { it.cells() }.toSet()

        ALL_POSITIONS.filterNot { it in shipCells }.forEach { board.shoot(it) }

        assertFalse(board.allShipsSunk)
    }

    @Test
    fun `shot outside the board throws`() {
        val board = boardWithFullFleet()

        assertThrows<IllegalArgumentException> { board.shoot(Position(10, 0)) }
        assertThrows<IllegalArgumentException> { board.shoot(Position(0, -1)) }
    }

    private fun boardWithFullFleet(): Board {
        return Board().apply { FULL_FLEET.forEach { placeShip(it) } }
    }

    private companion object {
        val FULL_FLEET = listOf(
            ShipPlacement(5, Position(0, 0), HORIZONTAL),
            ShipPlacement(4, Position(0, 2), HORIZONTAL),
            ShipPlacement(4, Position(5, 2), HORIZONTAL),
            ShipPlacement(3, Position(0, 4), HORIZONTAL),
            ShipPlacement(3, Position(4, 4), HORIZONTAL),
            ShipPlacement(3, Position(8, 4), VERTICAL),
            ShipPlacement(2, Position(0, 6), HORIZONTAL),
            ShipPlacement(2, Position(3, 6), HORIZONTAL),
            ShipPlacement(2, Position(0, 8), HORIZONTAL),
            ShipPlacement(2, Position(3, 8), HORIZONTAL),
        )
    }
}
