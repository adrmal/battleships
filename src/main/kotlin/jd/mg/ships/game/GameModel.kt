package jd.mg.ships.game

import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot

enum class Player {
    PLAYER_1,
    PLAYER_2;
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
