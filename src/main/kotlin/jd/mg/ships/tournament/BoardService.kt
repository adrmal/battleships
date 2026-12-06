package jd.mg.ships.tournament

import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot

class BoardService(
    private val boardRepository: BoardRepository,
) {

    fun getBoard(boardId: String): Board {
        TODO("Implement me")
    }

    fun placeShip(ship: ShipPlacement, boardId: String) {
        TODO("Implement me")
    }

    fun shoot(position: Position): Shot {
        TODO("Implement me")
    }
}