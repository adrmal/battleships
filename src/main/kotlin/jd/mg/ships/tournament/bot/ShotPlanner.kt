package jd.mg.ships.tournament.bot

import jd.mg.ships.tournament.ALL_SHIP_SIZES
import jd.mg.ships.tournament.BOARD_SIZE
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import kotlin.math.pow
import kotlin.random.Random

class ShotPlanner(private val random: Random) {

    private val cellStates = Array(BOARD_SIZE * BOARD_SIZE) { CellState.UNKNOWN }
    private val remainingShipSizes = ALL_SHIP_SIZES.toMutableList()

    fun registerShot(shot: Shot) {
        when (shot.result) {
            ShotResult.MISS -> setState(shot.position, CellState.MISS)
            ShotResult.HIT -> setState(shot.position, CellState.HIT)
            ShotResult.SUNK -> registerSunkShip(shot)
        }
    }

    fun chooseShot(availablePositions: List<Position>): Position {
        val candidates = availablePositions.filter { it.isOnBoard() && stateOf(it) == CellState.UNKNOWN }
            .ifEmpty { availablePositions }
        val scores = probabilityScores()
        val bestScore = candidates.maxOf { scores[it.index()] }
        val bestPositions = candidates.filter { scores[it.index()] == bestScore }
        return bestPositions.random(random)
    }

    private fun registerSunkShip(shot: Shot) {
        val sunkShip = shot.sunkShip
        if (sunkShip == null) {
            setState(shot.position, CellState.HIT)
            return
        }
        sunkShip.cells().filter { it.isOnBoard() }.forEach { setState(it, CellState.SUNK) }
        sunkShip.cells().flatMap { it.edgeNeighbours() }
            .filter { it.isOnBoard() && stateOf(it) == CellState.UNKNOWN }
            .forEach { setState(it, CellState.MISS) }
        remainingShipSizes.remove(sunkShip.size)
    }

    private fun probabilityScores(): DoubleArray {
        val huntScores = DoubleArray(BOARD_SIZE * BOARD_SIZE)
        val targetScores = DoubleArray(BOARD_SIZE * BOARD_SIZE)
        val shipCounts = remainingShipSizes.groupingBy { it }.eachCount()
        for ((size, count) in shipCounts) {
            for (ship in allPlacements(size)) {
                val cells = ship.cells()
                if (!isPossible(cells)) {
                    continue
                }
                val coveredHits = cells.count { stateOf(it) == CellState.HIT }
                val scores = if (coveredHits > 0) targetScores else huntScores
                val weight = count * TARGET_WEIGHT_BASE.pow(coveredHits)
                cells.filter { stateOf(it) == CellState.UNKNOWN }.forEach { scores[it.index()] += weight }
            }
        }
        return if (targetScores.any { it > 0.0 }) targetScores else huntScores
    }

    private fun isPossible(cells: List<Position>): Boolean {
        if (cells.any { stateOf(it) == CellState.MISS || stateOf(it) == CellState.SUNK }) {
            return false
        }
        val cellSet = cells.toSet()
        return cells.flatMap { it.edgeNeighbours() }
            .filter { it.isOnBoard() && it !in cellSet }
            .none { stateOf(it) == CellState.HIT || stateOf(it) == CellState.SUNK }
    }

    private fun stateOf(position: Position): CellState {
        return cellStates[position.index()]
    }

    private fun setState(position: Position, state: CellState) {
        if (position.isOnBoard()) {
            cellStates[position.index()] = state
        }
    }

    private enum class CellState {
        UNKNOWN,
        MISS,
        HIT,
        SUNK,
    }

    companion object {
        private const val TARGET_WEIGHT_BASE = 50.0
    }
}

private fun Position.index(): Int {
    return y * BOARD_SIZE + x
}
