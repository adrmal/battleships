package jd.mg.ships.rules

import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.math.abs

/**
 * Board geometry and fleet rules shared by the game engine and the bot.
 */
object GameRules {
    const val BOARD_SIZE = 10

    /** Sizes of all ships in a complete fleet, largest first. */
    val FLEET_SHIP_SIZES: List<Int> = listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2)

    /** Every position on the board, ordered row by row. */
    val ALL_POSITIONS: List<Position> =
        (0 until BOARD_SIZE).flatMap { y -> (0 until BOARD_SIZE).map { x -> Position(x, y) } }
}

fun Position.isOnBoard(): Boolean = x in 0 until GameRules.BOARD_SIZE && y in 0 until GameRules.BOARD_SIZE

/** Positions sharing an edge with this one that lie on the board. */
fun Position.orthogonalNeighbors(): List<Position> =
    listOf(Position(x - 1, y), Position(x + 1, y), Position(x, y - 1), Position(x, y + 1)).filter { it.isOnBoard() }

/** Positions covered by the ship, starting from its first cell. */
fun ShipPlacement.cells(): List<Position> =
    (0 until size).map { offset ->
        when (direction) {
            Direction.HORIZONTAL -> Position(position.x + offset, position.y)
            Direction.VERTICAL -> Position(position.x, position.y + offset)
        }
    }

fun ShipPlacement.fitsOnBoard(): Boolean = size > 0 && cells().all { it.isOnBoard() }

/** True when the ships overlap or share an edge. Touching only by corners is allowed. */
fun ShipPlacement.conflictsWith(other: ShipPlacement): Boolean {
    val otherCells = other.cells()
    return cells().any { cell -> otherCells.any { abs(cell.x - it.x) + abs(cell.y - it.y) <= 1 } }
}

/** True when the ship fits on the board and does not conflict with any ship of [fleet]. */
fun ShipPlacement.canJoin(fleet: Collection<ShipPlacement>): Boolean =
    fitsOnBoard() && fleet.none { conflictsWith(it) }
