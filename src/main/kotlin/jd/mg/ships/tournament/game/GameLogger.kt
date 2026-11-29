package jd.mg.ships.tournament.game

import java.io.Writer
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import jd.mg.ships.tournament.api.Direction.*
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult.*
import jd.mg.ships.tournament.game.Player.*

/**
 * Writes the game log from the perspective of [PLAYER_1]:
 * own ship placements, own and enemy shots, the result and finally the enemy fleet.
 */
class GameLogger(
    private val output: Writer,
) : AutoCloseable {

    fun logPlaceShip(player: Player, ship: ShipPlacement) {
        if (player == PLAYER_1) {
            log("place-ship: ${format(ship)}")
        }
    }

    fun logShot(player: Player, shot: Shot) {
        val event = when (player) {
            PLAYER_1 -> "shot"
            PLAYER_2 -> "enemy-shot"
        }
        log("$event: pos=${format(shot.position)} result=${format(shot)}")
    }

    fun logGameOver(result: GameResult, contestant1: Contestant, contestant2: Contestant) {
        val outcome = when (result.winner.player) {
            PLAYER_1 -> "win"
            PLAYER_2 -> "loss"
        }
        val shots = contestant1.getShotsFired()
        val enemyShots = contestant2.getShotsFired()
        log("game-over: result=$outcome total-shots=$shots enemy-total-shots=$enemyShots")
        contestant2.board.placements.forEach { log("enemy-ship: ${format(it)}") }
    }

    override fun close() {
        output.close()
    }

    private fun log(text: String) {
        val time = LocalDateTime.now().format(TIME_FORMAT)
        output.write("$time $text\n")
    }

    private fun format(ship: ShipPlacement): String {
        val direction = when (ship.direction) {
            HORIZONTAL -> "horizontal"
            VERTICAL -> "vertical"
        }
        return "size=${ship.size} pos=${format(ship.position)} dir=$direction"
    }

    private fun format(position: Position): String {
        return "(${position.x},${position.y})"
    }

    private fun format(shot: Shot): String {
        return when (shot.result) {
            MISS -> "miss"
            HIT -> "hit"
            SUNK -> "sunk ship-size=${shot.sunkShip?.size}"
        }
    }

    companion object {
        private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")
        private val FILE_TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

        fun fileName(startTime: LocalDateTime): String {
            return "ships-game-${startTime.format(FILE_TIMESTAMP_FORMAT)}.log"
        }
    }
}
