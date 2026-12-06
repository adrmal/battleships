package jd.mg.ships.tournament

import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult

class BoardService(
    private val boardRepository: BoardRepository,
) {

    fun getBoard(boardId: String): Board {
        return boardRepository.findById(boardId)
            ?: Board(id = boardId, ships = emptyList(), shots = emptyList())
                .also { boardRepository.save(it) }
    }

    fun placeShip(ship: ShipPlacement, boardId: String) {
        val board = getBoard(boardId)
        validatePlacement(ship, board)

        boardRepository.save(board.copy(ships = board.ships + ship))
    }

    fun shoot(position: Position, boardId: String): Shot {
        val board = getBoard(boardId)
        validateShot(position, board)

        val hitShip = board.ships.firstOrNull { position in it.cells() }
        val shotPositions = board.shots.map { it.position }.toSet() + position
        val shot = when {
            hitShip == null -> Shot(position, ShotResult.MISS)
            hitShip.cells().all { it in shotPositions } -> Shot(position, ShotResult.SUNK, hitShip)
            else -> Shot(position, ShotResult.HIT)
        }

        boardRepository.save(board.copy(shots = board.shots + shot))
        return shot
    }

    private fun validatePlacement(ship: ShipPlacement, board: Board) {
        if (board.allShipsPlaced) {
            throw InvalidPlacementException("All ships are already placed on board ${board.id}")
        }
        val remainingSizes = ALL_SHIP_SIZES.toMutableList().apply { board.ships.forEach { remove(it.size) } }
        if (ship.size !in remainingSizes) {
            throw InvalidPlacementException("No ship of size ${ship.size} left to place, remaining: $remainingSizes")
        }
        val cells = ship.cells()
        if (cells.any { !it.isOnBoard() }) {
            throw InvalidPlacementException("Ship $ship does not fit on the board")
        }
        val blockedCells = board.ships.flatMap { it.cells() }.flatMap { it.withEdgeNeighbours() }.toSet()
        if (cells.any { it in blockedCells }) {
            throw InvalidPlacementException("Ship $ship overlaps or shares an edge with another ship")
        }
    }

    private fun validateShot(position: Position, board: Board) {
        if (!board.allShipsPlaced) {
            throw InvalidShotException("Not all ships are placed on board ${board.id}")
        }
        if (!position.isOnBoard()) {
            throw InvalidShotException("Position $position is outside the board")
        }
        if (board.shots.any { it.position == position }) {
            throw InvalidShotException("Position $position has already been shot")
        }
    }
}

private fun ShipPlacement.cells(): List<Position> {
    return (0 until size).map { offset ->
        when (direction) {
            Direction.HORIZONTAL -> Position(position.x + offset, position.y)
            Direction.VERTICAL -> Position(position.x, position.y + offset)
        }
    }
}

private fun Position.isOnBoard(): Boolean {
    return x in 0 until BOARD_SIZE && y in 0 until BOARD_SIZE
}

private fun Position.withEdgeNeighbours(): List<Position> {
    return listOf(
        this,
        Position(x - 1, y),
        Position(x + 1, y),
        Position(x, y - 1),
        Position(x, y + 1),
    )
}
