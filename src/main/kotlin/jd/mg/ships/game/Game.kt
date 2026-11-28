package jd.mg.ships.game

import jd.mg.ships.game.GameEndReason.*
import jd.mg.ships.game.Player.*
import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Plays a single game of battleships between two bots.
 *
 * Rules enforced on top of the board rules:
 * - after an invalid move (rejected ship, unavailable shot position or an exception) the same player tries again,
 * - [MAX_CONSECUTIVE_INVALID_MOVES] invalid moves in a row lose the game,
 * - a bot call exceeding [MOVE_TIME_LIMIT] loses the game.
 */
class Game(
    player1: Bot,
    player2: Bot,
    private val listener: GameListener,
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
        listener.onGameOver(gameResult)
        return gameResult
    }

    private fun playGame(executor: MoveExecutor): GameResult {
        placeFleet(contestant1, executor)?.let { endReason -> return buildGameResult(PLAYER_1, endReason) }
        placeFleet(contestant2, executor)?.let { endReason -> return buildGameResult(PLAYER_2, endReason) }

        var attacker = if (Random.nextBoolean()) contestant1 else contestant2
        while (true) {
            val defender = opponentOf(attacker)
            shoot(attacker, defender, executor)?.let { endReason -> return buildGameResult(attacker.player, endReason) }
            if (defender.board.allShipsSunk) {
                return buildGameResult(defender.player, ALL_SHIPS_SUNK)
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
            is MoveOutcome.Failed -> return contestant.registerInvalidMove("placeShip failed: ${outcome.error}")
            MoveOutcome.TimedOut -> return MOVE_TIMEOUT
        }
        val error = board.placementError(ship)
        if (error != null) {
            return contestant.registerInvalidMove("rejected ship placement: $error")
        }
        board.placeShip(ship)
        contestant.consecutiveInvalidMoves = 0
        listener.onShipPlaced(contestant.player, ship)
        return null
    }

    /** Returns the reason the attacker lost during the turn, or null when a valid shot was made. */
    private fun shoot(attacker: Contestant, defender: Contestant, executor: MoveExecutor): GameEndReason? {
        while (true) {
            val available = attacker.availableTargets()
            val outcome = executor.execute { attacker.bot.chooseShot(available) }
            val position = when (outcome) {
                is MoveOutcome.Completed -> outcome.value
                is MoveOutcome.Failed -> {
                    attacker.registerInvalidMove("chooseShot failed: ${outcome.error}")?.let { return it }
                    continue
                }
                MoveOutcome.TimedOut -> return MOVE_TIMEOUT
            }
            if (position !in attacker.untargetedPositions) {
                attacker.registerInvalidMove("position $position is not available")?.let { return it }
                continue
            }

            attacker.untargetedPositions -= position
            attacker.consecutiveInvalidMoves = 0
            val shot = defender.board.shoot(position)
            listener.onShot(attacker.player, shot)
            if (defender.board.allShipsSunk) {
                return null
            }

            when (val notification = executor.execute { attacker.bot.onShotResult(shot) }) {
                is MoveOutcome.Completed -> Unit
                is MoveOutcome.Failed -> listener.onWarning(attacker.player, "onShotResult failed: ${notification.error}")
                is MoveOutcome.TimedOut -> return MOVE_TIMEOUT
            }
            return null
        }
    }

    private fun buildGameResult(loser: Player, endReason: GameEndReason): GameResult {
        return GameResult(
            winner = when (loser) {
                PLAYER_1 -> PLAYER_2
                PLAYER_2 -> PLAYER_1
            },
            reason = endReason,
            shotsFired = mapOf(
                PLAYER_1 to contestant1.shotsFired,
                PLAYER_2 to contestant2.shotsFired,
            ),
            fleets = mapOf(
                PLAYER_1 to contestant1.board.placements,
                PLAYER_2 to contestant2.board.placements,
            ),
        )
    }

    private fun opponentOf(contestant: Contestant): Contestant {
        return when (contestant.player) {
            PLAYER_1 -> contestant2
            PLAYER_2 -> contestant1
        }
    }

    private inner class Contestant(val player: Player, val bot: Bot) {
        val board = Board()
        /** Positions on the opponent's board not shot at yet, in row-by-row order. */
        val untargetedPositions: MutableSet<Position> = LinkedHashSet(ALL_POSITIONS)
        var consecutiveInvalidMoves = 0

        val shotsFired: Int get() = ALL_POSITIONS.size - untargetedPositions.size

        fun availableTargets(): List<Position> = untargetedPositions.toList()

        /** Records an invalid move; returns the loss reason when the limit has been reached. */
        fun registerInvalidMove(message: String): GameEndReason? {
            consecutiveInvalidMoves++
            listener.onWarning(player, message)
            return TOO_MANY_INVALID_MOVES.takeIf { consecutiveInvalidMoves >= MAX_CONSECUTIVE_INVALID_MOVES }
        }
    }

    companion object {
        const val BOARD_SIZE = 10

        /** Sizes of all ships in a complete fleet, largest first. */
        val FLEET_SHIP_SIZES: List<Int> = listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2)

        /** Every position on the board, ordered row by row. */
        val ALL_POSITIONS: List<Position> =
            (0 until BOARD_SIZE).flatMap { y -> (0 until BOARD_SIZE).map { x -> Position(x, y) } }

        private const val MAX_CONSECUTIVE_INVALID_MOVES: Int = 3
        private val MOVE_TIME_LIMIT: Duration = 500.milliseconds
    }
}
