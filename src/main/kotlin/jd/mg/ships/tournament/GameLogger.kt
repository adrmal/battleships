package jd.mg.ships.tournament

import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import java.time.Clock

class GameLogger(
    private val logWriter: LogWriter,
    private val clock: Clock,
) {

    fun logPlacedShip(ship: ShipPlacement) {
        TODO("Implement me")
    }

    fun logEnemyShip(ship: ShipPlacement) {
        TODO("Implement me")
    }

    fun logShot(shot: Shot) {
        TODO("Implement me")
    }

    fun logEnemyShot(shot: Shot) {
        TODO("Implement me")
    }

    fun logGameOver(won: Boolean, totalShots: Int, totalEnemyShots: Int) {
        TODO("Implement me")
    }
}

interface LogWriter {

    fun writeLine(line: String)
}
