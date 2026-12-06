package jd.mg.ships.tournament.database

import jd.mg.ships.tournament.Board
import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class InMemoryBoardRepositoryTest {

    private val boardRepository = InMemoryBoardRepository()

    @Test
    fun `returns null for unknown board`() {
        assertNull(boardRepository.findById("unknown"))
    }

    @Test
    fun `returns saved board by id`() {
        val board = Board(id = "board-1", ships = emptyList(), shots = emptyList())
        boardRepository.save(board)

        assertEquals(board, boardRepository.findById("board-1"))
    }

    @Test
    fun `saving board with the same id replaces previous one`() {
        val board = Board(id = "board-1", ships = emptyList(), shots = emptyList())
        boardRepository.save(board)

        val updatedBoard = Board(id = "board-1", ships = listOf(ShipPlacement(2, Position(0, 0), HORIZONTAL)), shots = emptyList())
        boardRepository.save(updatedBoard)

        assertEquals(updatedBoard, boardRepository.findById("board-1"))
    }

    @Test
    fun `keeps boards with different ids separately`() {
        val firstBoard = Board(id = "board-1", ships = emptyList(), shots = emptyList())
        boardRepository.save(firstBoard)

        val secondBoard = Board(id = "board-2", ships = listOf(ShipPlacement(2, Position(0, 0), HORIZONTAL)), shots = emptyList())
        boardRepository.save(secondBoard)

        assertEquals(firstBoard, boardRepository.findById("board-1"))
        assertEquals(secondBoard, boardRepository.findById("board-2"))
    }
}
