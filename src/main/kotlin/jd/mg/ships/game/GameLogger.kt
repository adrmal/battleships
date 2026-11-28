package jd.mg.ships.game

import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import java.io.Writer
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Writes the game log from the perspective of [Player.PLAYER_1]:
 * own ship placements, own and enemy shots, the result and finally the enemy fleet.
 */
class GameLogger(
    private val output: Writer,
) : GameListener, AutoCloseable {

    override fun onShipPlaced(player: Player, ship: ShipPlacement) {
        if (player == Player.PLAYER_1) {
            writeLine("place-ship: ${format(ship)}")
        }
    }

    override fun onShot(player: Player, shot: Shot) {
        val event = if (player == Player.PLAYER_1) {
            "shot"
        } else {
            "enemy-shot"
        }
        writeLine("$event: pos=${format(shot.position)} result=${format(shot)}")
    }

    override fun onGameOver(result: GameResult) {
        val outcome = if (result.winner == Player.PLAYER_1) {
            "win"
        } else {
            "loss"
        }
        val shots = result.shotsFired[Player.PLAYER_1] ?: 0
        val enemyShots = result.shotsFired[Player.PLAYER_2] ?: 0
        writeLine("game-over: result=$outcome total-shots=$shots enemy-total-shots=$enemyShots")
        result.fleets[Player.PLAYER_2].orEmpty().forEach { writeLine("enemy-ship: ${format(it)}") }
        output.flush()
    }

    override fun close() {
        output.close()
    }

    private fun writeLine(text: String) {
        val time = LocalDateTime.now().format(TIME_FORMAT)
        output.write("$time $text\n")
    }

    private fun format(ship: ShipPlacement): String {
        val direction = when (ship.direction) {
            Direction.HORIZONTAL -> "horizontal"
            Direction.VERTICAL -> "vertical"
        }
        return "size=${ship.size} pos=${format(ship.position)} dir=$direction"
    }

    private fun format(position: Position): String {
        return "(${position.x},${position.y})"
    }

    private fun format(shot: Shot): String {
        return when (shot.result) {
            ShotResult.MISS -> "miss"
            ShotResult.HIT -> "hit"
            ShotResult.SUNK -> "sunk ship-size=${shot.sunkShip?.size}"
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
