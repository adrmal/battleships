package jd.mg.ships.tournament

import jd.mg.ships.tournament.GameEndReason.*
import jd.mg.ships.tournament.Player.*
import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Direction.*
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult.*
import java.io.Writer
import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GameLoggerTest {

    private val output = InMemoryWriter()
    private val logger = GameLogger(output)

    @Test
    fun `every line starts with the time of day`() {
        logger.logPlaceShip(PLAYER_1, ShipPlacement(5, Position(9, 3), VERTICAL))
        logger.logShot(PLAYER_2, Shot(Position(5, 5), HIT))

        output.lines().forEach { line ->
            assertTrue(TIMESTAMP.containsMatchIn(line), "line without timestamp: $line")
        }
    }

    @Test
    fun `logs ship placements of player 1`() {
        logger.logPlaceShip(PLAYER_1, ShipPlacement(5, Position(9, 3), VERTICAL))
        logger.logPlaceShip(PLAYER_1, ShipPlacement(4, Position(0, 6), HORIZONTAL))

        assertEquals(
            listOf(
                "place-ship: size=5 pos=(9,3) dir=vertical",
                "place-ship: size=4 pos=(0,6) dir=horizontal",
            ),
            output.messages(),
        )
    }

    @Test
    fun `does not log ship placements of player 2`() {
        logger.logPlaceShip(PLAYER_2, ShipPlacement(5, Position(9, 3), VERTICAL))

        assertEquals(emptyList<String>(), output.messages())
    }

    @Test
    fun `logs shots of player 1 as own shots`() {
        logger.logShot(PLAYER_1, Shot(Position(0, 2), MISS))
        logger.logShot(PLAYER_1, Shot(Position(7, 2), HIT))

        assertEquals(
            listOf(
                "shot: pos=(0,2) result=miss",
                "shot: pos=(7,2) result=hit",
            ),
            output.messages(),
        )
    }

    @Test
    fun `logs shots of player 2 as enemy shots`() {
        logger.logShot(PLAYER_2, Shot(Position(5, 4), MISS))
        logger.logShot(PLAYER_2, Shot(Position(5, 5), HIT))

        assertEquals(
            listOf(
                "enemy-shot: pos=(5,4) result=miss",
                "enemy-shot: pos=(5,5) result=hit",
            ),
            output.messages(),
        )
    }

    @Test
    fun `logs the size of a sunk ship`() {
        logger.logShot(PLAYER_2, Shot(Position(7, 5), SUNK, ShipPlacement(4, Position(4, 5), HORIZONTAL)))

        assertEquals(listOf("enemy-shot: pos=(7,5) result=sunk ship-size=4"), output.messages())
    }

    @Test
    fun `logs a win with shot counts followed by the enemy fleet`() {
        val contestant1 = Contestant(PLAYER_1, UnusedBot())
        val contestant2 = Contestant(PLAYER_2, UnusedBot())
        contestant2.board.placeShip(ShipPlacement(5, Position(0, 5), HORIZONTAL))
        contestant2.board.placeShip(ShipPlacement(2, Position(9, 4), VERTICAL))
        repeat(3) { contestant1.shoot(ALL_POSITIONS[it]) }
        repeat(2) { contestant2.shoot(ALL_POSITIONS[it]) }

        logger.logGameOver(GameResult(contestant1, ALL_SHIPS_SUNK), contestant1, contestant2)

        assertEquals(
            listOf(
                "game-over: result=win total-shots=3 enemy-total-shots=2",
                "enemy-ship: size=5 pos=(0,5) dir=horizontal",
                "enemy-ship: size=2 pos=(9,4) dir=vertical",
            ),
            output.messages(),
        )
    }

    @Test
    fun `logs a loss when player 2 wins`() {
        val contestant1 = Contestant(PLAYER_1, UnusedBot())
        val contestant2 = Contestant(PLAYER_2, UnusedBot())

        logger.logGameOver(GameResult(contestant2, ALL_SHIPS_SUNK), contestant1, contestant2)

        assertEquals(listOf("game-over: result=loss total-shots=0 enemy-total-shots=0"), output.messages())
    }

    @Test
    fun `log file name contains the start date and time`() {
        val startTime = LocalDateTime.of(2026, 11, 19, 19, 59, 48)

        assertEquals("ships-game-20261119-195948.log", GameLogger.fileName(startTime))
    }

    @Test
    fun `closing the logger closes the output`() {
        logger.close()

        assertTrue(output.closed)
    }

    /** Keeps everything written to it in memory instead of a file. */
    private class InMemoryWriter : Writer() {
        private val buffer = StringBuilder()
        var closed = false
            private set

        override fun write(cbuf: CharArray, off: Int, len: Int) {
            buffer.appendRange(cbuf, off, off + len)
        }

        override fun flush() = Unit

        override fun close() {
            closed = true
        }

        fun lines(): List<String> = buffer.lines().filter { it.isNotEmpty() }

        /** Lines without the leading timestamp. */
        fun messages(): List<String> = lines().map { it.replaceFirst(TIMESTAMP, "") }
    }

    private class UnusedBot : Bot {
        override fun placeShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement =
            throw UnsupportedOperationException()

        override fun chooseShot(availablePositions: List<Position>): Position =
            throw UnsupportedOperationException()
    }

    private companion object {
        val TIMESTAMP = Regex("""^\d{2}:\d{2}:\d{2}\.\d{3} """)
    }
}
