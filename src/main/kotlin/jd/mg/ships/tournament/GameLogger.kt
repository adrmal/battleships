package jd.mg.ships.tournament

import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import java.io.Writer
import java.time.Clock
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class GameLogger(
    private val logWriter: Writer,
    private val clock: Clock,
) {

    fun logPlacedShip(ship: ShipPlacement) {
        log("place-ship: ${formatShip(ship)}")
    }

    fun logEnemyShip(ship: ShipPlacement) {
        log("enemy-ship: ${formatShip(ship)}")
    }

    fun logShot(shot: Shot) {
        log("shot: ${formatShot(shot)}")
    }

    fun logEnemyShot(shot: Shot) {
        log("enemy-shot: ${formatShot(shot)}")
    }

    fun logGameOver(won: Boolean, totalShots: Int, totalEnemyShots: Int) {
        val result = when (won) {
            true -> "win"
            false -> "loss"
        }
        log("game-over: result=$result total-shots=$totalShots enemy-total-shots=$totalEnemyShots")
    }

    private fun log(message: String) {
        val time = LocalTime.now(clock).format(TIME_FORMATTER)
        logWriter.appendLine("$time $message")
        logWriter.flush()
    }

    private fun formatShip(ship: ShipPlacement): String {
        return "size=${ship.size} pos=(${ship.position.x},${ship.position.y}) dir=${ship.direction.name.lowercase()}"
    }

    private fun formatShot(shot: Shot): String {
        val result = when (shot.result) {
            ShotResult.MISS -> "miss"
            ShotResult.HIT -> "hit"
            ShotResult.SUNK -> "sunk ship-size=${checkNotNull(shot.sunkShip) { "Sunk shot without ship: $shot" }.size}"
        }
        return "pos=(${shot.position.x},${shot.position.y}) result=$result"
    }

    companion object {
        private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")
    }
}
