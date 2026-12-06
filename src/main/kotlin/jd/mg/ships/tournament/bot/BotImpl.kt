package jd.mg.ships.tournament.bot

import jd.mg.ships.tournament.BOARD_SIZE
import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import kotlin.random.Random

class BotImpl(random: Random) : Bot {

    constructor() : this(Random.Default)

    private val fleetPlanner = FleetPlanner(random)
    private val shotPlanner = ShotPlanner(random)

    override fun placeShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement {
        return fleetPlanner.nextShip(ownFleet, remainingShipSizes)
    }

    override fun chooseShot(availablePositions: List<Position>): Position {
        return shotPlanner.chooseShot(availablePositions)
    }

    override fun onShotResult(shot: Shot) {
        shotPlanner.registerShot(shot)
    }
}

fun allPlacements(size: Int): List<ShipPlacement> {
    val horizontal = (0 until BOARD_SIZE).flatMap { y ->
        (0..BOARD_SIZE - size).map { x -> ShipPlacement(size, Position(x, y), Direction.HORIZONTAL) }
    }
    val vertical = (0..BOARD_SIZE - size).flatMap { y ->
        (0 until BOARD_SIZE).map { x -> ShipPlacement(size, Position(x, y), Direction.VERTICAL) }
    }
    return horizontal + vertical
}

fun ShipPlacement.cells(): List<Position> {
    return (0 until size).map { offset ->
        when (direction) {
            Direction.HORIZONTAL -> Position(position.x + offset, position.y)
            Direction.VERTICAL -> Position(position.x, position.y + offset)
        }
    }
}

fun Position.edgeNeighbours(): List<Position> {
    return listOf(
        Position(x - 1, y),
        Position(x + 1, y),
        Position(x, y - 1),
        Position(x, y + 1),
    )
}

fun Position.isOnBoard(): Boolean {
    return x in 0 until BOARD_SIZE && y in 0 until BOARD_SIZE
}
