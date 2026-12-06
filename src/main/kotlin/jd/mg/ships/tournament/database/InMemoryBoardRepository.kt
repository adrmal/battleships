package jd.mg.ships.tournament.database

import jd.mg.ships.tournament.Board
import jd.mg.ships.tournament.BoardRepository

class InMemoryBoardRepository : BoardRepository {

    private val boards = mutableMapOf<String, Board>()

    override fun findById(boardId: String): Board? {
        return boards[boardId]
    }

    override fun save(board: Board) {
        boards[board.id] = board
    }
}
