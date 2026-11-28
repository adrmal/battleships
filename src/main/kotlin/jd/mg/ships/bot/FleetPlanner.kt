package jd.mg.ships.bot

import jd.mg.ships.rules.GameRules
import jd.mg.ships.rules.canJoin
import jd.mg.ships.rules.fitsOnBoard
import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.random.Random

/**
 * Plans a complete, random and valid fleet layout and hands it out one ship at a time.
 *
 * The plan is recomputed whenever it stops matching the state reported by the game,
 * e.g. when a proposed ship was rejected.
 */
internal class FleetPlanner(private val random: Random) {
    private var plan: List<ShipPlacement> = emptyList()
    private var lastProposal: ShipPlacement? = null

    fun nextShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement {
        require(remainingShipSizes.isNotEmpty()) { "No ships left to place" }

        val proposalRejected = lastProposal?.let { it !in ownFleet } ?: false
        if (proposalRejected || !planMatches(ownFleet, remainingShipSizes)) {
            plan = createPlan(ownFleet, remainingShipSizes)
        }
        return plan.first { it !in ownFleet }.also { lastProposal = it }
    }

    private fun planMatches(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): Boolean {
        val pendingSizes = plan.filterNot { it in ownFleet }.map { it.size }
        return plan.containsAll(ownFleet) && pendingSizes.sorted() == remainingShipSizes.sorted()
    }

    private fun createPlan(fixedShips: List<ShipPlacement>, sizesToPlace: List<Int>): List<ShipPlacement> {
        val sizes = sizesToPlace.sortedDescending()
        repeat(MAX_ATTEMPTS) {
            val search = Search(sizes)
            if (search.run(fixedShips.toMutableList(), 0)) return search.result
        }
        return fixedShips + fallbackShip(fixedShips, sizes.first())
    }

    /** Best effort when no complete layout exists: any legal spot for one ship, or a guaranteed rejection. */
    private fun fallbackShip(fixedShips: List<ShipPlacement>, size: Int): ShipPlacement =
        candidatePlacements(size).firstOrNull { it.canJoin(fixedShips) } ?: candidatePlacements(size).first()

    private fun candidatePlacements(size: Int): List<ShipPlacement> =
        GameRules.ALL_POSITIONS
            .flatMap { position -> Direction.entries.map { ShipPlacement(size, position, it) } }
            .filter { it.fitsOnBoard() }
            .shuffled(random)

    /** Randomized depth-first search with a node budget, so a single unlucky attempt cannot take long. */
    private inner class Search(private val sizes: List<Int>) {
        private var nodesLeft = NODE_BUDGET_PER_ATTEMPT
        var result: List<ShipPlacement> = emptyList()
            private set

        fun run(placed: MutableList<ShipPlacement>, index: Int): Boolean {
            if (index == sizes.size) {
                result = placed.toList()
                return true
            }
            for (candidate in candidatePlacements(sizes[index])) {
                if (--nodesLeft < 0) return false
                if (!candidate.canJoin(placed)) continue
                placed.add(candidate)
                if (run(placed, index + 1)) return true
                placed.removeLast()
            }
            return false
        }
    }

    private companion object {
        const val MAX_ATTEMPTS = 20
        const val NODE_BUDGET_PER_ATTEMPT = 20_000
    }
}
