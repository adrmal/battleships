package jd.mg.ships.tournament

import jd.mg.ships.tournament.api.Shot

class GameService(
    private val boardService: BoardService,
    private val gameLogger: GameLogger,
) {

    fun playGame() {
        TODO("Implement me")
    }

    fun drawPlayerOrder(): Pair<Player, Player> {
        TODO("Implement me")
    }

    fun placeShip(player: Player) {
        val ownBoard = boardService.getBoard(player.ownBoardId)
        val ship = bot.placeShip(ownBoard.ships, ALL_SHIP_SIZES - ownBoard.ships.map { it.size })
        boardService.placeShip(ship, ownBoard.id)
    }

    fun shoot(player: Player): Shot {
        val opponentBoard = boardService.getBoard(player.opponentBoardId)
        val shotPosition = bot.chooseShot(opponentBoard.availablePositions)
        return boardService.shoot(shotPosition, opponentBoard.id)
    }
}