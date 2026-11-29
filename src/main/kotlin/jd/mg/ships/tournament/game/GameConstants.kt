package jd.mg.ships.tournament.game

import jd.mg.ships.tournament.api.Position

const val BOARD_SIZE = 10
val ALL_SHIP_SIZES: List<Int> = listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2)
val ALL_POSITIONS: List<Position> = (0 until BOARD_SIZE).flatMap { y -> (0 until BOARD_SIZE).map { x -> Position(x, y) } }
