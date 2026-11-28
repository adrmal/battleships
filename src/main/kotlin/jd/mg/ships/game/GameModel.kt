package jd.mg.ships.game

import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot

enum class Player {
    PLAYER_1,
    PLAYER_2,
    ;

    val opponent: Player
        get() = when (this) {
            PLAYER_1 -> PLAYER_2
            PLAYER_2 -> PLAYER_1
        }
}

enum class GameEndReason {
    ALL_SHIPS_SUNK,
    TOO_MANY_INVALID_MOVES,
    MOVE_TIMEOUT,
}

data class GameResult(
    val winner: Player,
    val reason: GameEndReason,
    val shotsFired: Map<Player, Int>,
    val fleets: Map<Player, List<ShipPlacement>>,
)

/** Receives game events as they happen. All methods are called from the thread running the game. */
interface GameListener {
    fun onShipPlaced(player: Player, ship: ShipPlacement) = Unit

    fun onShot(player: Player, shot: Shot) = Unit

    /** A rejected move or another bot misbehaviour that did not end the game. */
    fun onWarning(player: Player, message: String) = Unit

    fun onGameOver(result: GameResult) = Unit
}

/** Forwards every event to all [listeners] in order. */
class CompositeGameListener(private vararg val listeners: GameListener) : GameListener {
    override fun onShipPlaced(player: Player, ship: ShipPlacement) = listeners.forEach { it.onShipPlaced(player, ship) }

    override fun onShot(player: Player, shot: Shot) = listeners.forEach { it.onShot(player, shot) }

    override fun onWarning(player: Player, message: String) = listeners.forEach { it.onWarning(player, message) }

    override fun onGameOver(result: GameResult) = listeners.forEach { it.onGameOver(result) }
}
