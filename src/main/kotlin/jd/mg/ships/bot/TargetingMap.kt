package jd.mg.ships.bot

import jd.mg.ships.rules.GameRules
import jd.mg.ships.rules.GameRules.BOARD_SIZE
import jd.mg.ships.rules.cells
import jd.mg.ships.rules.fitsOnBoard
import jd.mg.ships.rules.isOnBoard
import jd.mg.ships.rules.orthogonalNeighbors
import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import kotlin.random.Random

/**
 * Bot's knowledge of the opponent's board and the shot selection based on it.
 *
 * Every shot goes to the cell covered by the largest number of ship placements that are still
 * consistent with the known results:
 * - no ship covers a miss, a sunk ship or a cell next to a sunk ship (ships never share edges),
 * - a placement covering hit cells is weighted heavily, so unsunk ships are finished first,
 * - a placement must not share an edge with a hit it does not cover, because that hit belongs to another ship.
 */
internal class TargetingMap {
    private enum class Cell { UNKNOWN, MISS, HIT, SUNK, EMPTY }

    private val cells = Array(BOARD_SIZE * BOARD_SIZE) { Cell.UNKNOWN }
    private val remainingShipSizes = GameRules.FLEET_SHIP_SIZES.toMutableList()

    fun record(shot: Shot) {
        if (!shot.position.isOnBoard()) return
        when (shot.result) {
            ShotResult.MISS -> cells[shot.position.index] = Cell.MISS
            ShotResult.HIT -> cells[shot.position.index] = Cell.HIT
            ShotResult.SUNK -> {
                val ship = shot.sunkShip
                if (ship == null || !ship.fitsOnBoard()) cells[shot.position.index] = Cell.HIT else recordSunk(ship)
            }
        }
    }

    fun bestShot(availablePositions: List<Position>, random: Random): Position {
        require(availablePositions.isNotEmpty()) { "No positions available" }

        val candidates = availablePositions
            .filter { it.isOnBoard() && cells[it.index] == Cell.UNKNOWN }
            .ifEmpty { return availablePositions.random(random) }

        val hasUnsunkHits = cells.any { it == Cell.HIT }
        var scores = placementScores(requireHit = hasUnsunkHits)
        if (hasUnsunkHits && candidates.none { scores[it.index] > 0 }) {
            scores = placementScores(requireHit = false)
        }

        val bestScore = candidates.maxOf { scores[it.index] }
        return candidates.filter { scores[it.index] == bestScore }.random(random)
    }

    private fun recordSunk(ship: ShipPlacement) {
        val shipCells = ship.cells()
        shipCells.forEach { cells[it.index] = Cell.SUNK }
        shipCells
            .flatMap { it.orthogonalNeighbors() }
            .filter { cells[it.index] == Cell.UNKNOWN }
            .forEach { cells[it.index] = Cell.EMPTY }
        remainingShipSizes.remove(ship.size)
    }

    private fun placementScores(requireHit: Boolean): LongArray {
        val scores = LongArray(cells.size)
        for ((size, count) in remainingShipSizes.groupingBy { it }.eachCount()) {
            for (placement in PLACEMENTS[size].orEmpty()) {
                val hits = coveredHitsIfPossible(placement) ?: continue
                if (requireHit && hits == 0) continue
                val weight = count * HIT_WEIGHTS[hits]
                for (cell in placement.cells) {
                    if (cells[cell] == Cell.UNKNOWN) scores[cell] += weight
                }
            }
        }
        return scores
    }

    /** Number of hits the placement covers, or null when the placement contradicts known results. */
    private fun coveredHitsIfPossible(placement: IndexedPlacement): Int? {
        var hits = 0
        for (cell in placement.cells) {
            when (cells[cell]) {
                Cell.UNKNOWN -> Unit
                Cell.HIT -> hits++
                else -> return null
            }
        }
        if (placement.border.any { cells[it] == Cell.HIT }) return null
        return hits
    }

    /** A possible ship location expressed as board indices: its cells and the cells sharing an edge with it. */
    private class IndexedPlacement(val cells: IntArray, val border: IntArray)

    private companion object {
        /** Weight multipliers for placements covering 0..5 hits. */
        val HIT_WEIGHTS = LongArray(6) { hits -> pow(50L, hits) }

        val PLACEMENTS: Map<Int, List<IndexedPlacement>> =
            GameRules.FLEET_SHIP_SIZES.distinct().associateWith { size ->
                GameRules.ALL_POSITIONS
                    .flatMap { position -> Direction.entries.map { ShipPlacement(size, position, it) } }
                    .filter { it.fitsOnBoard() }
                    .map { ship ->
                        val shipCells = ship.cells()
                        val border = shipCells.flatMap { it.orthogonalNeighbors() }.distinct() - shipCells.toSet()
                        IndexedPlacement(
                            cells = shipCells.map { it.index }.toIntArray(),
                            border = border.map { it.index }.toIntArray(),
                        )
                    }
            }

        val Position.index: Int get() = y * BOARD_SIZE + x

        fun pow(base: Long, exponent: Int): Long = (0 until exponent).fold(1L) { acc, _ -> acc * base }
    }
}
