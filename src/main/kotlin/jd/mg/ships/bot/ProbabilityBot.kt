package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot

/**
 * Battleships bot that places its fleet randomly and shoots at the cell most likely to hold a ship.
 *
 * See [FleetPlanner] for ship placement and [TargetingMap] for shot selection.
 */
class ProbabilityBot : Bot {

    private val fleetPlanner = FleetPlanner()
    private val targetingMap = TargetingMap()

    override fun placeShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement {
        return fleetPlanner.nextShip(ownFleet, remainingShipSizes)
    }

    override fun chooseShot(availablePositions: List<Position>): Position {
        return targetingMap.bestShot(availablePositions)
    }

    override fun onShotResult(shot: Shot) {
        targetingMap.record(shot)
    }
}
