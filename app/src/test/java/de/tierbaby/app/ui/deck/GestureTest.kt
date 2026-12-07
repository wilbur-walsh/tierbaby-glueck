package de.tierbaby.app.ui.deck

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GestureTest {
    @Test
    fun everyGesture_hasOwnSymbol_andJoySymbols() {
        assertEquals(Gesture.entries.size, Gesture.entries.map { it.symbol }.toSet().size)
        Gesture.entries.forEach { assertTrue(it.name, it.joySymbols.isNotEmpty()) }
    }
}
