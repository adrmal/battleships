package jd.mg.ships.game

import jd.mg.ships.rules.GameRules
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
 * - [maxConsecutiveInvalidMoves] invalid moves in a row lose the game,
 * - a bot call exceeding [moveTimeLimit] loses the game.
 */
class GameEngine(
    player1: Bot,
    player2: Bot,
    private val listener: GameListener = object : GameListener {},
    private val random: Random = Random.Default,
    private val moveTimeLimit: Duration = 500.milliseconds,
    private val maxConsecutiveInvalidMoves: Int = 3,
) {
    private val contestants = mapOf(
        Player.PLAYER_1 to Contestant(Player.PLAYER_1, player1),
        Player.PLAYER_2 to Contestant(Player.PLAYER_2, player2),
    )
    private var played = false

    fun play(): GameResult {
        check(!played) { "A GameEngine plays only one game" }
        played = true

        val result = MoveExecutor(moveTimeLimit).use { executor ->
            playGame(executor)
        }
        listener.onGameOver(result)
        return result
    }

    private fun playGame(executor: MoveExecutor): GameResult {
        for (contestant in contestants.values) {
            placeFleet(contestant, executor)?.let { reason -> return resultWhenLost(contestant.player, reason) }
        }

        var attacker = contestants.getValue(Player.entries.random(random))
        while (true) {
            val defender = contestants.getValue(attacker.player.opponent)
            takeTurn(attacker, defender, executor)?.let { reason -> return resultWhenLost(attacker.player, reason) }
            if (defender.board.allShipsSunk) return resultWhenLost(defender.player, GameEndReason.ALL_SHIPS_SUNK)
            attacker = defender
        }
    }

    /** Returns the reason the contestant lost while placing ships, or null when the fleet is complete. */
    private fun placeFleet(contestant: Contestant, executor: MoveExecutor): GameEndReason? {
        val board = contestant.board
        while (!board.isFleetComplete) {
            val outcome = executor.execute { contestant.bot.placeShip(board.placements, board.remainingShipSizes) }
            val ship = when (outcome) {
                is MoveOutcome.Completed -> outcome.value
                is MoveOutcome.Failed -> {
                    contestant.registerInvalidMove("placeShip failed: ${outcome.error}")?.let { return it }
                    continue
                }
                MoveOutcome.TimedOut -> return GameEndReason.MOVE_TIMEOUT
            }
            val error = board.placementError(ship)
            if (error != null) {
                contestant.registerInvalidMove("rejected ship placement: $error")?.let { return it }
                continue
            }
            board.place(ship)
            contestant.consecutiveInvalidMoves = 0
            listener.onShipPlaced(contestant.player, ship)
        }
        return null
    }

    /** Returns the reason the attacker lost during the turn, or null when a valid shot was made. */
    private fun takeTurn(attacker: Contestant, defender: Contestant, executor: MoveExecutor): GameEndReason? {
        while (true) {
            val available = attacker.availableTargets()
            val outcome = executor.execute { attacker.bot.chooseShot(available) }
            val position = when (outcome) {
                is MoveOutcome.Completed -> outcome.value
                is MoveOutcome.Failed -> {
                    attacker.registerInvalidMove("chooseShot failed: ${outcome.error}")?.let { return it }
                    continue
                }
                MoveOutcome.TimedOut -> return GameEndReason.MOVE_TIMEOUT
            }
            if (position !in attacker.untargetedPositions) {
                attacker.registerInvalidMove("position $position is not available")?.let { return it }
                continue
            }

            attacker.untargetedPositions -= position
            attacker.consecutiveInvalidMoves = 0
            val shot = defender.board.receiveShot(position)
            listener.onShot(attacker.player, shot)
            if (defender.board.allShipsSunk) return null

            when (val notification = executor.execute { attacker.bot.onShotResult(shot) }) {
                is MoveOutcome.Completed -> Unit
                is MoveOutcome.Failed -> listener.onWarning(attacker.player, "onShotResult failed: ${notification.error}")
                MoveOutcome.TimedOut -> return GameEndReason.MOVE_TIMEOUT
            }
            return null
        }
    }

    private fun resultWhenLost(loser: Player, reason: GameEndReason) = GameResult(
        winner = loser.opponent,
        reason = reason,
        shotsFired = contestants.mapValues { (_, contestant) -> contestant.shotsFired },
        fleets = contestants.mapValues { (_, contestant) -> contestant.board.placements },
    )

    private inner class Contestant(val player: Player, val bot: Bot) {
        val board = FleetBoard()
        /** Positions on the opponent's board not shot at yet, in row-by-row order. */
        val untargetedPositions: MutableSet<Position> = LinkedHashSet(GameRules.ALL_POSITIONS)
        var consecutiveInvalidMoves = 0

        val shotsFired: Int get() = GameRules.ALL_POSITIONS.size - untargetedPositions.size

        fun availableTargets(): List<Position> = untargetedPositions.toList()

        /** Records an invalid move; returns the loss reason when the limit has been reached. */
        fun registerInvalidMove(message: String): GameEndReason? {
            consecutiveInvalidMoves++
            listener.onWarning(player, message)
            return GameEndReason.TOO_MANY_INVALID_MOVES.takeIf { consecutiveInvalidMoves >= maxConsecutiveInvalidMoves }
        }
    }
}
