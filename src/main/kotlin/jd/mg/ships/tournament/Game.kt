package jd.mg.ships.tournament

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult

data class Player(
    val id: String,
    val ownBoardId: String,
    val opponentBoardId: String,
    val bot: Bot,
)

data class GameResult(
    val winner: Player,
    val loser: Player,
    val reason: GameEndReason,
)

enum class GameEndReason {
    ALL_SHIPS_SUNK,
    INVALID_MOVES,
    MOVE_TIMEOUT,
}

data class Board(
    val id: String,
    val ships: List<ShipPlacement>,
    val shots: List<Shot>,
) {

    val availablePositions: List<Position> = ALL_BOARD_POSITIONS - shots.map { it.position }
    val allShipsPlaced: Boolean = ships.size == ALL_SHIP_SIZES.size
    val allShipsSunk: Boolean = allShipsPlaced && shots.count { it.result == ShotResult.SUNK } == ships.size
}

sealed class InvalidMoveException(message: String) : RuntimeException(message)

class InvalidPlacementException(message: String) : InvalidMoveException(message)

class InvalidShotException(message: String) : InvalidMoveException(message)

const val BOARD_SIZE = 10
val ALL_BOARD_POSITIONS: List<Position> = (0 until BOARD_SIZE).flatMap { y ->
    (0 until BOARD_SIZE).map { x ->
        Position(x, y)
    }
}
val ALL_SHIP_SIZES: List<Int> = listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2)
const val MAX_CONSECUTIVE_INVALID_MOVES = 3