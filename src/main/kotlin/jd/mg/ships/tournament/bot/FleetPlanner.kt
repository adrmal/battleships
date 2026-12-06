package jd.mg.ships.tournament.bot

import jd.mg.ships.tournament.ALL_SHIP_SIZES
import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.random.Random

class FleetPlanner(private val random: Random) {

    private var plannedFleet: List<ShipPlacement> = emptyList()

    fun nextShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement {
        val plannedShip = nextPlannedShip(ownFleet, remainingShipSizes)
        if (plannedShip != null) {
            return plannedShip
        }
        val completedFleet = completeFleet(ownFleet, remainingShipSizes)
        if (completedFleet != null) {
            plannedFleet = ownFleet + completedFleet
            return completedFleet.first()
        }
        return anyValidShip(ownFleet, remainingShipSizes)
    }

    private fun nextPlannedShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement? {
        if (!plannedFleet.containsAll(ownFleet)) {
            return null
        }
        val notPlacedShips = plannedFleet - ownFleet.toSet()
        if (notPlacedShips.map { it.size }.sorted() != remainingShipSizes.sorted()) {
            return null
        }
        return notPlacedShips.firstOrNull()
    }

    private fun completeFleet(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): List<ShipPlacement>? {
        val blockedCells = ownFleet.flatMap { blockedCellsOf(it) }.toMutableSet()
        val search = FleetSearch(remainingShipSizes.sortedDescending(), blockedCells)
        return search.run()
    }

    private fun anyValidShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement {
        val blockedCells = ownFleet.flatMap { blockedCellsOf(it) }.toSet()
        val sizes = remainingShipSizes.ifEmpty { ALL_SHIP_SIZES }.distinct().sortedDescending()
        for (size in sizes) {
            val candidates = allPlacements(size).filter { ship -> ship.cells().none { it in blockedCells } }
            if (candidates.isNotEmpty()) {
                return candidates.random(random)
            }
        }
        return ShipPlacement(sizes.first(), Position(0, 0), Direction.HORIZONTAL)
    }

    private inner class FleetSearch(
        private val sizes: List<Int>,
        private val blockedCells: MutableSet<Position>,
    ) {

        private var remainingSteps = MAX_SEARCH_STEPS
        private val placedShips = ArrayDeque<ShipPlacement>()

        fun run(): List<ShipPlacement>? {
            return if (place(0)) placedShips.toList() else null
        }

        private fun place(index: Int): Boolean {
            if (index == sizes.size) {
                return true
            }
            val candidates = allPlacements(sizes[index])
                .filter { ship -> ship.cells().none { it in blockedCells } }
                .shuffled(random)
            for (ship in candidates) {
                if (remainingSteps-- <= 0) {
                    return false
                }
                val newlyBlocked = blockedCellsOf(ship).filter { blockedCells.add(it) }
                placedShips.addLast(ship)
                if (place(index + 1)) {
                    return true
                }
                placedShips.removeLast()
                blockedCells.removeAll(newlyBlocked.toSet())
            }
            return false
        }
    }

    companion object {
        private const val MAX_SEARCH_STEPS = 20_000
    }
}

private fun blockedCellsOf(ship: ShipPlacement): List<Position> {
    return ship.cells().flatMap { listOf(it) + it.edgeNeighbours() }.filter { it.isOnBoard() }
}
