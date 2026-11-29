package jd.mg.ships.tournament.game

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.game.Game.Companion.ALL_POSITIONS
import jd.mg.ships.tournament.game.GameEndReason.TOO_MANY_INVALID_MOVES

class Contestant(
    val player: Player,
    val bot: Bot,
) {
    val board = Board()

    private val availableOpponentPositions: MutableSet<Position> = LinkedHashSet(ALL_POSITIONS)
    private var consecutiveInvalidMoves = 0

    fun shoot(position: Position) {
        availableOpponentPositions.remove(position)
    }

    fun registerInvalidMove(): GameEndReason? {
        consecutiveInvalidMoves++
        return TOO_MANY_INVALID_MOVES.takeIf { consecutiveInvalidMoves >= MAX_CONSECUTIVE_INVALID_MOVES }
    }

    fun resetInvalidMoves() {
        consecutiveInvalidMoves = 0
    }

    fun getShotsFired(): Int {
        return ALL_POSITIONS.size - availableOpponentPositions.size
    }

    fun getAvailableOpponentPositions(): List<Position> {
        return availableOpponentPositions.toList()
    }

    companion object {
        private const val MAX_CONSECUTIVE_INVALID_MOVES: Int = 3
    }
}

enum class Player {
    PLAYER_1,
    PLAYER_2;
}
