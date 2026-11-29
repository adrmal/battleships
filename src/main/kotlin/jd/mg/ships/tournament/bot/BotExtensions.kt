package jd.mg.ships.tournament.bot

import jd.mg.ships.tournament.api.Direction.*
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.game.Game.Companion.BOARD_SIZE
import kotlin.math.abs

fun Position.isOnBoard(): Boolean = x in 0 until BOARD_SIZE && y in 0 until BOARD_SIZE

/** Positions sharing an edge with this one that lie on the board. */
fun Position.orthogonalNeighbors(): List<Position> =
    listOf(Position(x - 1, y), Position(x + 1, y), Position(x, y - 1), Position(x, y + 1)).filter { it.isOnBoard() }

/** Positions covered by the ship, starting from its first cell. */
fun ShipPlacement.cells(): List<Position> =
    (0 until size).map { offset ->
        when (direction) {
            HORIZONTAL -> Position(position.x + offset, position.y)
            VERTICAL -> Position(position.x, position.y + offset)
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
