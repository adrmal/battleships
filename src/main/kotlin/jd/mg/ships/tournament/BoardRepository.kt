package jd.mg.ships.tournament

interface BoardRepository {

    fun findById(boardId: String): Board?

    fun save(board: Board)
}
