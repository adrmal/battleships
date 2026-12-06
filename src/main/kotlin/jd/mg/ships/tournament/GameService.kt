package jd.mg.ships.tournament

import jd.mg.ships.tournament.api.Shot
import java.time.Duration
import kotlin.random.Random

class GameService(
    private val boardService: BoardService,
    private val gameLogger: GameLogger,
    private val random: Random,
    private val moveTimeLimit: Duration = DEFAULT_MOVE_TIME_LIMIT,
) {

    fun playGame(player1: Player, player2: Player): GameResult {
        val result = playRounds(player1, player2, BotCaller(moveTimeLimit))
        logGameOver(player1, result)
        return result
    }

    fun drawPlayerOrder(player1: Player, player2: Player): Pair<Player, Player> {
        return if (random.nextBoolean()) Pair(player1, player2) else Pair(player2, player1)
    }

    private fun playRounds(player1: Player, player2: Player, botCaller: BotCaller): GameResult {
        for ((player, opponent) in listOf(Pair(player1, player2), Pair(player2, player1))) {
            val forfeit = placeFleet(player, botCaller)
            if (forfeit != null) {
                logPlacedShips(player1)
                return GameResult(winner = opponent, loser = player, reason = forfeit)
            }
        }
        logPlacedShips(player1)

        var (shooter, target) = drawPlayerOrder(player1, player2)
        while (true) {
            val outcome = makeMove { shoot(shooter, botCaller) }
            when (outcome) {
                is MoveOutcome.Forfeited -> return GameResult(winner = target, loser = shooter, reason = outcome.reason)
                is MoveOutcome.Accepted -> logShot(player1, shooter, outcome.value)
            }
            if (boardService.getBoard(shooter.opponentBoardId).allShipsSunk) {
                return GameResult(winner = shooter, loser = target, reason = GameEndReason.ALL_SHIPS_SUNK)
            }
            val previousShooter = shooter
            shooter = target
            target = previousShooter
        }
    }

    private fun placeFleet(player: Player, botCaller: BotCaller): GameEndReason? {
        while (!boardService.getBoard(player.ownBoardId).allShipsPlaced) {
            val outcome = makeMove { placeShip(player, botCaller) }
            if (outcome is MoveOutcome.Forfeited) {
                return outcome.reason
            }
        }
        return null
    }

    private fun <T> makeMove(move: () -> T): MoveOutcome<T> {
        repeat(MAX_CONSECUTIVE_INVALID_MOVES) {
            try {
                return MoveOutcome.Accepted(move())
            } catch (_: MoveTimeoutException) {
                return MoveOutcome.Forfeited(GameEndReason.MOVE_TIMEOUT)
            } catch (_: InvalidMoveException) {
                return@repeat
            } catch (_: BotFailureException) {
                return@repeat
            }
        }
        return MoveOutcome.Forfeited(GameEndReason.INVALID_MOVES)
    }

    private fun placeShip(player: Player, botCaller: BotCaller) {
        val ownBoard = boardService.getBoard(player.ownBoardId)
        val remainingShipSizes = ALL_SHIP_SIZES.toMutableList()
        ownBoard.ships.forEach { remainingShipSizes.remove(it.size) }
        val ship = botCaller.call { player.bot.placeShip(ownBoard.ships, remainingShipSizes.toList()) }
        boardService.placeShip(ship, ownBoard.id)
    }

    private fun shoot(player: Player, botCaller: BotCaller): Shot {
        val opponentBoard = boardService.getBoard(player.opponentBoardId)
        val shotPosition = botCaller.call { player.bot.chooseShot(opponentBoard.availablePositions) }
        val shot = boardService.shoot(shotPosition, opponentBoard.id)
        notifyShotResult(player, shot, botCaller)
        return shot
    }

    private fun notifyShotResult(player: Player, shot: Shot, botCaller: BotCaller) {
        try {
            botCaller.call { player.bot.onShotResult(shot) }
        } catch (_: BotFailureException) {
            return
        }
    }

    private fun logPlacedShips(player1: Player) {
        boardService.getBoard(player1.ownBoardId).ships.forEach { gameLogger.logPlacedShip(it) }
    }

    private fun logShot(player1: Player, shooter: Player, shot: Shot) {
        if (shooter == player1) {
            gameLogger.logShot(shot)
        } else {
            gameLogger.logEnemyShot(shot)
        }
    }

    private fun logGameOver(player1: Player, result: GameResult) {
        val totalShots = boardService.getBoard(player1.opponentBoardId).shots.size
        val totalEnemyShots = boardService.getBoard(player1.ownBoardId).shots.size
        gameLogger.logGameOver(result.winner == player1, totalShots, totalEnemyShots)
        boardService.getBoard(player1.opponentBoardId).ships.forEach { gameLogger.logEnemyShip(it) }
    }

    companion object {
        val DEFAULT_MOVE_TIME_LIMIT: Duration = Duration.ofMillis(500)
    }
}
