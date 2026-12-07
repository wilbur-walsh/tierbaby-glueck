package de.tierbaby.app.ui.deck

import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Deterministische Uhr: jedes Frame vergeht 16 ms, ohne echte Zeit. */
internal class FakeFrameClock : MonotonicFrameClock {
    private var nanos = 0L
    override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
        nanos += 16_000_000L
        return onFrame(nanos)
    }
}

class SwipeCardStateTest {
    private fun state() = SwipeCardState(thresholdPx = 100f, liftPx = 20f, hopPx = 10f)

    @Test
    fun initial() {
        val s = state()
        assertEquals(0f, s.offsetX)
        assertEquals(0f, s.offsetY)
        assertEquals(0f, s.hop)
        assertFalse(s.isFlying)
        assertEquals(0f, s.progress)
    }

    @Test
    fun drag_accumulates_andProgressIsClamped() {
        val s = state()
        s.drag(30f, 5f)
        s.drag(20f, -2f)
        assertEquals(50f, s.offsetX)
        assertEquals(3f, s.offsetY)
        assertEquals(0.5f, s.progress)
        s.drag(500f, 0f)
        assertEquals(1f, s.progress)
        s.drag(-2000f, 0f)
        assertEquals(-1f, s.progress)
    }

    @Test
    fun shouldFling_branches() {
        val s = state()
        // weder weit noch schnell
        assertFalse(s.shouldFling(0f, 1000f, 20f))
        // schnell, aber zu kurz gezogen
        s.drag(10f, 0f)
        assertFalse(s.shouldFling(2000f, 1000f, 20f))
        // schnell und weit genug (Mindestdistanz)
        s.drag(15f, 0f)
        assertTrue(s.shouldFling(-2000f, 1000f, 20f))
        // weit genug zu langsam
        assertFalse(s.shouldFling(500f, 1000f, 20f))
        // ueber Schwelle, auch ohne Tempo
        s.drag(100f, 0f)
        assertTrue(s.shouldFling(0f, 1000f, 20f))
    }

    @Test
    fun shouldFling_negativeOffsetOverThreshold() {
        val s = state()
        s.drag(-101f, 0f)
        assertTrue(s.shouldFling(0f, 1000f, 20f))
    }

    @Test
    fun flingDirection() {
        val s = state()
        assertEquals(1f, s.flingDirection)
        s.drag(-5f, 0f)
        assertEquals(-1f, s.flingDirection)
        s.drag(10f, 0f)
        assertEquals(1f, s.flingDirection)
    }

    @Test
    fun flyOut_movesCardAway_andLocks() = runTest {
        val s = state()
        s.drag(10f, 0f)
        withContext(FakeFrameClock()) {
            assertTrue(s.flyOut(1f, 500f))
            assertTrue(s.isFlying)
            assertEquals(500f, s.offsetX, 0.01f)
            assertEquals(-20f, s.offsetY, 0.01f)
            // zweiter Aufruf: abgelehnt
            assertFalse(s.flyOut(-1f, 500f))
        }
        // Drag waehrend des Flugs wird ignoriert
        s.drag(50f, 50f)
        assertEquals(500f, s.offsetX, 0.01f)
    }

    @Test
    fun settle_returnsToOrigin() = runTest {
        val s = state()
        s.drag(60f, 30f)
        withContext(FakeFrameClock()) { s.settle() }
        assertEquals(0f, s.offsetX, 0.5f)
        assertEquals(0f, s.offsetY, 0.5f)
    }

    @Test
    fun celebrate_andBounce_endAtRest() = runTest {
        val s = state()
        withContext(FakeFrameClock()) {
            s.celebrate()
            assertEquals(0f, s.hop, 0.5f)
            s.bounce()
            assertEquals(0f, s.hop, 0.5f)
        }
    }
}
