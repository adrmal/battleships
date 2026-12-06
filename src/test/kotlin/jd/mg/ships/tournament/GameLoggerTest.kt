package jd.mg.ships.tournament

import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult.HIT
import jd.mg.ships.tournament.api.ShotResult.MISS
import jd.mg.ships.tournament.api.ShotResult.SUNK
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GameLoggerTest {

    private val logWriter = InMemoryLogWriter()
    private val clock = MutableClock(Instant.parse("2026-11-19T19:59:48.680Z"), ZoneOffset.UTC)
    private val gameLogger = GameLogger(logWriter, clock)

    @Test
    fun `logs placed ship`() {
        gameLogger.logPlacedShip(ShipPlacement(5, Position(9, 3), VERTICAL))

        assertEquals(listOf("19:59:48.680 place-ship: size=5 pos=(9,3) dir=vertical"), logWriter.lines)
    }

    @Test
    fun `logs horizontal placed ship`() {
        gameLogger.logPlacedShip(ShipPlacement(4, Position(0, 6), HORIZONTAL))

        assertEquals(listOf("19:59:48.680 place-ship: size=4 pos=(0,6) dir=horizontal"), logWriter.lines)
    }

    @Test
    fun `logs enemy ship`() {
        gameLogger.logEnemyShip(ShipPlacement(3, Position(0, 7), VERTICAL))

        assertEquals(listOf("19:59:48.680 enemy-ship: size=3 pos=(0,7) dir=vertical"), logWriter.lines)
    }

    @Test
    fun `logs missed shot`() {
        gameLogger.logShot(Shot(Position(0, 2), MISS))

        assertEquals(listOf("19:59:48.680 shot: pos=(0,2) result=miss"), logWriter.lines)
    }

    @Test
    fun `logs hit shot`() {
        gameLogger.logShot(Shot(Position(7, 2), HIT))

        assertEquals(listOf("19:59:48.680 shot: pos=(7,2) result=hit"), logWriter.lines)
    }

    @Test
    fun `logs sunk shot with ship size`() {
        gameLogger.logShot(Shot(Position(2, 5), SUNK, ShipPlacement(5, Position(0, 5), HORIZONTAL)))

        assertEquals(listOf("19:59:48.680 shot: pos=(2,5) result=sunk ship-size=5"), logWriter.lines)
    }

    @Test
    fun `logs missed enemy shot`() {
        gameLogger.logEnemyShot(Shot(Position(5, 4), MISS))

        assertEquals(listOf("19:59:48.680 enemy-shot: pos=(5,4) result=miss"), logWriter.lines)
    }

    @Test
    fun `logs hit enemy shot`() {
        gameLogger.logEnemyShot(Shot(Position(5, 5), HIT))

        assertEquals(listOf("19:59:48.680 enemy-shot: pos=(5,5) result=hit"), logWriter.lines)
    }

    @Test
    fun `logs sunk enemy shot with ship size`() {
        gameLogger.logEnemyShot(Shot(Position(7, 5), SUNK, ShipPlacement(4, Position(4, 5), HORIZONTAL)))

        assertEquals(listOf("19:59:48.680 enemy-shot: pos=(7,5) result=sunk ship-size=4"), logWriter.lines)
    }

    @Test
    fun `logs won game`() {
        gameLogger.logGameOver(won = true, totalShots = 52, totalEnemyShots = 51)

        assertEquals(listOf("19:59:48.680 game-over: result=win total-shots=52 enemy-total-shots=51"), logWriter.lines)
    }

    @Test
    fun `logs lost game`() {
        gameLogger.logGameOver(won = false, totalShots = 48, totalEnemyShots = 48)

        assertEquals(listOf("19:59:48.680 game-over: result=loss total-shots=48 enemy-total-shots=48"), logWriter.lines)
    }

    @Test
    fun `every line has time of logging`() {
        gameLogger.logShot(Shot(Position(0, 2), MISS))
        clock.set(Instant.parse("2026-11-19T19:59:48.681Z"))
        gameLogger.logEnemyShot(Shot(Position(5, 5), HIT))
        clock.set(Instant.parse("2026-11-19T20:59:50.786Z"))
        gameLogger.logShot(Shot(Position(6, 0), MISS))

        assertEquals(
            listOf(
                "19:59:48.680 shot: pos=(0,2) result=miss",
                "19:59:48.681 enemy-shot: pos=(5,5) result=hit",
                "20:59:50.786 shot: pos=(6,0) result=miss",
            ),
            logWriter.lines,
        )
    }

    @Test
    fun `time is formatted with leading zeros`() {
        clock.set(Instant.parse("2026-11-19T03:04:05.006Z"))

        gameLogger.logShot(Shot(Position(0, 0), MISS))

        assertEquals(listOf("03:04:05.006 shot: pos=(0,0) result=miss"), logWriter.lines)
    }

    @Test
    fun `logs lines in the order of calls`() {
        gameLogger.logPlacedShip(ShipPlacement(2, Position(9, 0), VERTICAL))
        gameLogger.logShot(Shot(Position(0, 2), MISS))
        gameLogger.logEnemyShot(Shot(Position(9, 0), HIT))
        gameLogger.logShot(Shot(Position(1, 2), MISS))
        gameLogger.logEnemyShot(Shot(Position(9, 1), SUNK, ShipPlacement(2, Position(9, 0), VERTICAL)))
        gameLogger.logGameOver(won = false, totalShots = 2, totalEnemyShots = 2)
        gameLogger.logEnemyShip(ShipPlacement(2, Position(3, 0), HORIZONTAL))

        assertEquals(
            listOf(
                "19:59:48.680 place-ship: size=2 pos=(9,0) dir=vertical",
                "19:59:48.680 shot: pos=(0,2) result=miss",
                "19:59:48.680 enemy-shot: pos=(9,0) result=hit",
                "19:59:48.680 shot: pos=(1,2) result=miss",
                "19:59:48.680 enemy-shot: pos=(9,1) result=sunk ship-size=2",
                "19:59:48.680 game-over: result=loss total-shots=2 enemy-total-shots=2",
                "19:59:48.680 enemy-ship: size=2 pos=(3,0) dir=horizontal",
            ),
            logWriter.lines,
        )
    }

    private class InMemoryLogWriter : LogWriter {

        val lines = mutableListOf<String>()

        override fun writeLine(line: String) {
            lines.add(line)
        }
    }

    private class MutableClock(
        private var instant: Instant,
        private val zone: ZoneId,
    ) : Clock() {

        fun set(newInstant: Instant) {
            instant = newInstant
        }

        override fun instant(): Instant {
            return instant
        }

        override fun getZone(): ZoneId {
            return zone
        }

        override fun withZone(zone: ZoneId): Clock {
            return MutableClock(instant, zone)
        }
    }
}
