package jd.mg.ships.tournament.bot

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot

class ProbabilityBot : Bot {

    private val ownFleetPlanner = OwnFleetPlanner()
    private val opponentBoard = OpponentBoard()

    override fun placeShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement {
        return ownFleetPlanner.nextShip(ownFleet, remainingShipSizes)
    }

    override fun chooseShot(availablePositions: List<Position>): Position {
        return opponentBoard.chooseBestShot(availablePositions)
    }

    override fun onShotResult(shot: Shot) {
        opponentBoard.recordShot(shot)
    }
}
