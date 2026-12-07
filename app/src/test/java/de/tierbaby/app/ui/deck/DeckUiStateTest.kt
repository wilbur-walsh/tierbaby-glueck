package de.tierbaby.app.ui.deck

import androidx.compose.ui.graphics.Color
import de.tierbaby.app.data.model.Animal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeckUiStateTest {
    private val animal = Animal("a", "A", emptyList(), Color.White, Color.Black, Color.Gray)

    @Test
    fun cardUiState_defaults() {
        val c = CardUiState(key = 1, animal = animal, line = "l")
        assertFalse(c.isCute)
        assertFalse(c.hasHeart)
        assertNull(c.nickname)
        assertTrue(c.gestures.isEmpty())
    }

    @Test
    fun deckUiState_defaultHasNoPrompt() {
        val c = CardUiState(1, animal, "l")
        val s = DeckUiState(topCard = c, underCard = c.copy(key = 2), seenCount = 5)
        assertNull(s.namePrompt)
        assertEquals(5L, s.seenCount)
    }

    @Test
    fun namePrompt_startsWithAsk() {
        assertEquals(NamePromptStep.AskForName, NamePromptUiState(animal, hasHeart = true).step)
        assertEquals(2, NamePromptStep.entries.size)
    }

    @Test
    fun swipeDirection_values() {
        assertEquals(listOf(SwipeDirection.Left, SwipeDirection.Right), SwipeDirection.entries)
    }
}
