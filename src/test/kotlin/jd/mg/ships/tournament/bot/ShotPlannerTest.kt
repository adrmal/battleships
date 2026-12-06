package jd.mg.ships.tournament.bot

import jd.mg.ships.tournament.ALL_BOARD_POSITIONS
import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult.HIT
import jd.mg.ships.tournament.api.ShotResult.MISS
import jd.mg.ships.tournament.api.ShotResult.SUNK
import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShotPlannerTest {

    private val shotPlanner = ShotPlanner(Random(1))
    private val shotPositions = mutableSetOf<Position>()

    @Test
    fun `chooses only available positions`() {
        val available = listOf(Position(3, 3), Position(7, 1), Position(0, 9))

        val position = shotPlanner.chooseShot(available)

        assertTrue(position in available)
    }

    @Test
    fun `first shot is aimed at the centre of the board`() {
        val position = shotPlanner.chooseShot(ALL_BOARD_POSITIONS)

        assertTrue(position.x in 3..6 && position.y in 3..6, "position: $position")
    }

    @Test
    fun `prefers position not known to be empty`() {
        register(Shot(Position(0, 0), MISS))

        val position = shotPlanner.chooseShot(listOf(Position(0, 0), Position(5, 5)))

        assertEquals(Position(5, 5), position)
    }

    @Test
    fun `shoots next to a hit`() {
        register(Shot(Position(5, 5), HIT))

        val position = chooseShot()

        assertTrue(position in setOf(Position(4, 5), Position(6, 5), Position(5, 4), Position(5, 6)))
    }

    @Test
    fun `shoots next to a hit in the corner`() {
        register(Shot(Position(0, 0), HIT))

        val position = chooseShot()

        assertTrue(position in setOf(Position(1, 0), Position(0, 1)))
    }

    @Test
    fun `does not shoot next to a hit where a miss was registered`() {
        register(Shot(Position(5, 5), HIT))
        register(Shot(Position(6, 5), MISS))
        register(Shot(Position(5, 4), MISS))
        register(Shot(Position(5, 6), MISS))

        val position = chooseShot()

        assertEquals(Position(4, 5), position)
    }

    @Test
    fun `continues along horizontal line of hits`() {
        register(Shot(Position(4, 5), HIT))
        register(Shot(Position(5, 5), HIT))

        val position = chooseShot()

        assertTrue(position in setOf(Position(3, 5), Position(6, 5)))
    }

    @Test
    fun `continues along vertical line of hits`() {
        register(Shot(Position(2, 3), HIT))
        register(Shot(Position(2, 4), HIT))

        val position = chooseShot()

        assertTrue(position in setOf(Position(2, 2), Position(2, 5)))
    }

    @Test
    fun `continues on the other end of the line after a miss`() {
        register(Shot(Position(4, 5), HIT))
        register(Shot(Position(5, 5), HIT))
        register(Shot(Position(6, 5), MISS))

        val position = chooseShot()

        assertEquals(Position(3, 5), position)
    }

    @Test
    fun `does not shoot next to a sunk ship while other positions are left`() {
        register(Shot(Position(0, 0), HIT))
        register(Shot(Position(1, 0), SUNK, ShipPlacement(2, Position(0, 0), HORIZONTAL)))
        val neighbours = setOf(Position(2, 0), Position(0, 1), Position(1, 1))

        val positions = (1..50).map { chooseShot() }

        assertTrue(positions.none { it in neighbours })
    }

    @Test
    fun `returns to hunting after a ship is sunk`() {
        register(Shot(Position(0, 0), HIT))
        register(Shot(Position(0, 1), SUNK, ShipPlacement(2, Position(0, 0), VERTICAL)))

        val position = chooseShot()

        assertTrue(position.x in 3..6 && position.y in 3..6, "position: $position")
    }

    @Test
    fun `treats sunk result without ship as a hit`() {
        register(Shot(Position(5, 5), SUNK))

        val position = chooseShot()

        assertTrue(position in setOf(Position(4, 5), Position(6, 5), Position(5, 4), Position(5, 6)))
    }

    @Test
    fun `shoots known empty position when nothing else is left`() {
        register(Shot(Position(1, 0), SUNK, ShipPlacement(2, Position(0, 0), HORIZONTAL)))

        val position = shotPlanner.chooseShot(listOf(Position(2, 0)))

        assertEquals(Position(2, 0), position)
    }

    @Test
    fun `prefers area where more remaining ships fit`() {
        registerSmallAreas()

        val position = shotPlanner.chooseShot(listOf(Position(0, 0), Position(9, 9)))

        assertEquals(Position(0, 0), position)
    }

    @Test
    fun `ignores area too small for remaining ships`() {
        registerSmallAreas()
        register(Shot(Position(4, 3), SUNK, ShipPlacement(2, Position(3, 3), HORIZONTAL)))
        register(Shot(Position(7, 3), SUNK, ShipPlacement(2, Position(6, 3), HORIZONTAL)))
        register(Shot(Position(4, 5), SUNK, ShipPlacement(2, Position(3, 5), HORIZONTAL)))
        register(Shot(Position(7, 5), SUNK, ShipPlacement(2, Position(6, 5), HORIZONTAL)))

        val position = shotPlanner.chooseShot(listOf(Position(0, 0), Position(9, 9)))

        assertEquals(Position(9, 9), position)
    }

    private fun registerSmallAreas() {
        listOf(Position(2, 0), Position(2, 1), Position(0, 2), Position(1, 2), Position(6, 9), Position(9, 8))
            .forEach { register(Shot(it, MISS)) }
    }

    private fun register(shot: Shot) {
        shotPlanner.registerShot(shot)
        shotPositions.add(shot.position)
    }

    private fun chooseShot(): Position {
        return shotPlanner.chooseShot(ALL_BOARD_POSITIONS - shotPositions)
    }
}
