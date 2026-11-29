package jd.mg.ships.tournament.game

import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult.*
import jd.mg.ships.tournament.bot.canJoin
import jd.mg.ships.tournament.bot.cells
import jd.mg.ships.tournament.bot.isOnBoard
import jd.mg.ships.tournament.game.Game.Companion.ALL_SHIP_SIZES

/**
 * A player's own board: the ships they placed and the damage taken from the opponent.
 */
class Board {
    private val ships = mutableListOf<ShipState>()
    private val sizesToPlace = ALL_SHIP_SIZES.toMutableList()

    val placements: List<ShipPlacement> get() = ships.map { it.placement }
    val remainingShipSizes: List<Int> get() = sizesToPlace.toList()
    val isFleetComplete: Boolean get() = sizesToPlace.isEmpty()
    val allShipsSunk: Boolean get() = ships.all { it.isSunk }

    fun placeShip(ship: ShipPlacement) {
        placementError(ship)?.let { throw IllegalArgumentException(it) }
        ships += ShipState(ship)
        sizesToPlace.remove(ship.size)
    }

    fun shoot(position: Position): Shot {
        require(position.isOnBoard()) { "Position $position is off the board" }
        val ship = ships.firstOrNull { position in it.cells } ?: return Shot(position, MISS)
        ship.hits += position
        return if (ship.isSunk) {
            Shot(position, SUNK, ship.placement)
        } else {
            Shot(position, HIT)
        }
    }

    /** Returns null when the ship can be placed, otherwise the reason it cannot. */
    fun placementError(ship: ShipPlacement): String? {
        return when {
            ship.size !in sizesToPlace -> "no ship of size ${ship.size} left to place"
            !ship.canJoin(placements) -> "ship $ship is off the board, overlaps or shares an edge with another ship"
            else -> null
        }
    }

    private class ShipState(val placement: ShipPlacement) {
        val cells: Set<Position> = placement.cells().toSet()
        val hits = mutableSetOf<Position>()
        val isSunk: Boolean get() = hits.size == cells.size
    }
}
