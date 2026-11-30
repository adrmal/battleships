package jd.mg.ships.tournament

import jd.mg.ships.tournament.GameEndReason.*
import jd.mg.ships.tournament.Player.*
import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ContestantTest {

    private val bot = UnusedBot()
    private val contestant = Contestant(PLAYER_1, bot)

    @Test
    fun `starts with an empty board`() {
        assertEquals(emptyList<ShipPlacement>(), contestant.board.placements)
        assertFalse(contestant.board.isFleetComplete)
    }

    @Test
    fun `initially every opponent position is available in row by row order`() {
        assertEquals(ALL_POSITIONS, contestant.getAvailableOpponentPositions())
        assertEquals(0, contestant.getShotsFired())
    }

    @Test
    fun `shooting removes the position and counts the shot`() {
        contestant.shoot(Position(3, 4))

        assertEquals(ALL_POSITIONS - Position(3, 4), contestant.getAvailableOpponentPositions())
        assertEquals(1, contestant.getShotsFired())
    }

    @Test
    fun `available positions keep row by row order after shots`() {
        contestant.shoot(Position(9, 9))
        contestant.shoot(Position(0, 0))
        contestant.shoot(Position(5, 2))

        val expected = ALL_POSITIONS.filterNot { it in setOf(Position(9, 9), Position(0, 0), Position(5, 2)) }
        assertEquals(expected, contestant.getAvailableOpponentPositions())
        assertEquals(3, contestant.getShotsFired())
    }

    @Test
    fun `shooting the same position twice counts as one shot`() {
        contestant.shoot(Position(1, 1))
        contestant.shoot(Position(1, 1))

        assertEquals(1, contestant.getShotsFired())
    }

    @Test
    fun `third consecutive invalid move loses the game`() {
        assertNull(contestant.registerInvalidMove())
        assertNull(contestant.registerInvalidMove())
        assertEquals(TOO_MANY_INVALID_MOVES, contestant.registerInvalidMove())
    }

    @Test
    fun `resetting invalid moves starts the count again`() {
        contestant.registerInvalidMove()
        contestant.registerInvalidMove()

        contestant.resetInvalidMoves()

        assertNull(contestant.registerInvalidMove())
        assertNull(contestant.registerInvalidMove())
        assertEquals(TOO_MANY_INVALID_MOVES, contestant.registerInvalidMove())
    }

    /** Contestant only stores the bot, so none of its methods should be called. */
    private class UnusedBot : Bot {
        override fun placeShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement =
            throw UnsupportedOperationException()

        override fun chooseShot(availablePositions: List<Position>): Position =
            throw UnsupportedOperationException()
    }
}
