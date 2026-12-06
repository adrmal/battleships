package jd.mg.ships.tournament

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Shot
import java.time.Duration
import kotlin.random.Random

class GameService(
    private val boardService: BoardService,
    private val gameLogger: GameLogger,
    private val random: Random,
    moveTimeLimit: Duration = DEFAULT_MOVE_TIME_LIMIT,
) {

    private val botCaller = BotCaller(moveTimeLimit)

    fun playGame(player1: Pair<Player, Bot>, player2: Pair<Player, Bot>): GameResult {
        val (firstPlayer, firstBot) = player1
        val (secondPlayer, secondBot) = player2
        require(firstPlayer.id != secondPlayer.id) { "Players must have different ids: ${firstPlayer.id}" }
        val bots = mapOf(firstPlayer.id to firstBot, secondPlayer.id to secondBot)
        val result = playRounds(firstPlayer, secondPlayer, bots)
        logGameOver(firstPlayer, result)
        logEnemyShips(firstPlayer)
        return result
    }

    private fun drawPlayerOrder(player1: Player, player2: Player): Pair<Player, Player> {
        return if (random.nextBoolean()) Pair(player1, player2) else Pair(player2, player1)
    }

    private fun playRounds(player1: Player, player2: Player, bots: Map<String, Bot>): GameResult {
        for ((player, opponent) in listOf(Pair(player1, player2), Pair(player2, player1))) {
            val forfeit = placeFleet(player, bots.getValue(player.id))
            if (forfeit != null) {
                logPlacedShips(player1)
                return GameResult(winner = opponent, loser = player, reason = forfeit)
            }
        }
        logPlacedShips(player1)

        var (shooter, target) = drawPlayerOrder(player1, player2)
        while (true) {
            val shooterBot = bots.getValue(shooter.id)
            val outcome = makeMove { shoot(shooter, shooterBot) }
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

    private fun placeFleet(player: Player, bot: Bot): GameEndReason? {
        while (!boardService.getBoard(player.ownBoardId).allShipsPlaced) {
            val outcome = makeMove { placeShip(player, bot) }
            if (outcome is MoveOutcome.Forfeited) {
                return outcome.reason
            }
        }
        return null
    }

    private fun placeShip(player: Player, bot: Bot) {
        val ownBoard = boardService.getBoard(player.ownBoardId)
        val remainingShipSizes = ALL_SHIP_SIZES.toMutableList()
        ownBoard.ships.forEach { remainingShipSizes.remove(it.size) }
        val ship = botCaller.call { bot.placeShip(ownBoard.ships, remainingShipSizes.toList()) }
        boardService.placeShip(ship, ownBoard.id)
    }

    private fun shoot(player: Player, bot: Bot): Shot {
        val opponentBoard = boardService.getBoard(player.opponentBoardId)
        val shotPosition = botCaller.call { bot.chooseShot(opponentBoard.availablePositions) }
        val shot = boardService.shoot(shotPosition, opponentBoard.id)
        notifyShotResult(bot, shot)
        return shot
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

    private fun notifyShotResult(bot: Bot, shot: Shot) {
        try {
            botCaller.call { bot.onShotResult(shot) }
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
    }

    private fun logEnemyShips(player1: Player) {
        boardService.getBoard(player1.opponentBoardId).ships.forEach { gameLogger.logEnemyShip(it) }
    }

    companion object {
        val DEFAULT_MOVE_TIME_LIMIT: Duration = Duration.ofMillis(500)
    }
}
