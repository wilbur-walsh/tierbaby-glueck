package de.tierbaby.app.ui.deck

import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JoyStateTest {
    @Test
    fun initial_noJoy() {
        val j = JoyState()
        assertEquals(0f, j.progress)
        assertEquals(0f, j.laugh)
        assertTrue(j.symbols.isEmpty())
    }

    @Test
    fun play_setsSymbols_andEndsAtZero() = runTest {
        val j = JoyState()
        withContext(FakeFrameClock()) { j.play(Gesture.Treat) }
        assertEquals(Gesture.Treat.joySymbols, j.symbols)
        assertEquals(0f, j.progress)
        assertEquals(0f, j.laugh)
    }

    @Test
    fun play_canBeRepeatedWithOtherGesture() = runTest {
        val j = JoyState()
        withContext(FakeFrameClock()) {
            j.play(Gesture.Pet)
            j.play(Gesture.Cuddle)
        }
        assertEquals(Gesture.Cuddle.joySymbols, j.symbols)
    }
}
