package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import kotlin.random.Random

/**
 * Battleships bot that places its fleet randomly and shoots at the cell most likely to hold a ship.
 *
 * See [FleetPlanner] for ship placement and [TargetingMap] for shot selection.
 */
class ProbabilityBot internal constructor(private val random: Random) : Bot {
    constructor() : this(Random.Default)

    private val fleetPlanner = FleetPlanner(random)
    private val targetingMap = TargetingMap()

    override fun placeShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement =
        fleetPlanner.nextShip(ownFleet, remainingShipSizes)

    override fun chooseShot(availablePositions: List<Position>): Position =
        targetingMap.bestShot(availablePositions, random)

    override fun onShotResult(shot: Shot) = targetingMap.record(shot)
}
