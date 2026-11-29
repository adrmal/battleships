package jd.mg.ships.tournament.game

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.game.GameEndReason.*
import jd.mg.ships.tournament.game.Player.*
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class Game(
    player1: Bot,
    player2: Bot,
    private val gameLogger: GameLogger,
) {
    private val contestant1 = Contestant(PLAYER_1, player1)
    private val contestant2 = Contestant(PLAYER_2, player2)
    private var played = false

    fun play(): GameResult {
        check(!played) { "Game engine plays only one game!" }
        played = true

        val gameResult = MoveExecutor(MOVE_TIME_LIMIT).use { executor ->
            playGame(executor)
        }
        gameLogger.logGameOver(gameResult, contestant1, contestant2)
        return gameResult
    }

    private fun playGame(executor: MoveExecutor): GameResult {
        placeFleet(contestant1, executor)?.let { endReason -> return GameResult(winner = contestant2, reason = endReason) }
        placeFleet(contestant2, executor)?.let { endReason -> return GameResult(winner = contestant1, reason = endReason) }

        var attacker = if (Random.nextBoolean()) contestant1 else contestant2
        while (true) {
            val defender = opponentOf(attacker)
            shoot(attacker, defender, executor)?.let { endReason -> return GameResult(winner = defender, reason = endReason) }
            if (defender.board.allShipsSunk) {
                return GameResult(winner = attacker, reason = ALL_SHIPS_SUNK)
            }
            attacker = defender
        }
    }

    /** Returns the reason the contestant lost while placing ships, or null when the fleet is complete. */
    private fun placeFleet(contestant: Contestant, executor: MoveExecutor): GameEndReason? {
        while (!contestant.board.isFleetComplete) {
            placeShip(contestant, executor)?.let { return it }
        }
        return null
    }

    private fun placeShip(contestant: Contestant, executor: MoveExecutor): GameEndReason? {
        val board = contestant.board
        val outcome = executor.execute { contestant.bot.placeShip(board.placements, board.remainingShipSizes) }
        val ship = when (outcome) {
            is MoveOutcome.Completed -> outcome.value
            MoveOutcome.Failed -> return contestant.registerInvalidMove()
            MoveOutcome.TimedOut -> return MOVE_TIMEOUT
        }
        if (board.placementError(ship) != null) {
            return contestant.registerInvalidMove()
        }
        board.placeShip(ship)
        contestant.resetInvalidMoves()
        gameLogger.logPlaceShip(contestant.player, ship)
        return null
    }

    /** Returns the reason the attacker lost during the turn, or null when a valid shot was made. */
    private fun shoot(attacker: Contestant, defender: Contestant, executor: MoveExecutor): GameEndReason? {
        while (true) {
            val available = attacker.getAvailableOpponentPositions()
            val outcome = executor.execute { attacker.bot.chooseShot(available) }
            val position = when (outcome) {
                is MoveOutcome.Completed -> outcome.value
                MoveOutcome.Failed -> {
                    attacker.registerInvalidMove()?.let { return it }
                    continue
                }
                MoveOutcome.TimedOut -> return MOVE_TIMEOUT
            }
            if (position !in attacker.getAvailableOpponentPositions()) {
                attacker.registerInvalidMove()?.let { return it }
                continue
            }

            attacker.shoot(position)
            attacker.resetInvalidMoves()
            val shot = defender.board.shoot(position)
            gameLogger.logShot(attacker.player, shot)
            if (defender.board.allShipsSunk) {
                return null
            }

            when (executor.execute { attacker.bot.onShotResult(shot) }) {
                is MoveOutcome.Completed, MoveOutcome.Failed -> Unit
                MoveOutcome.TimedOut -> return MOVE_TIMEOUT
            }
            return null
        }
    }

    private fun opponentOf(contestant: Contestant): Contestant {
        return when (contestant.player) {
            PLAYER_1 -> contestant2
            PLAYER_2 -> contestant1
        }
    }

    companion object {
        const val BOARD_SIZE = 10
        val ALL_SHIP_SIZES: List<Int> = listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2)
        val ALL_POSITIONS: List<Position> = (0 until BOARD_SIZE).flatMap { y -> (0 until BOARD_SIZE).map { x -> Position(x, y) } }
        private val MOVE_TIME_LIMIT: Duration = 500.milliseconds
    }
}

data class GameResult(
    val winner: Contestant,
    val reason: GameEndReason,
)

enum class GameEndReason {
    ALL_SHIPS_SUNK,
    TOO_MANY_INVALID_MOVES,
    MOVE_TIMEOUT,
}
