package de.tierbaby.app.data.model

import androidx.compose.ui.graphics.Color
import de.tierbaby.app.data.local.Validation
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {

    private val animal = Animal(
        id = "x", name = "Tiername", lines = listOf("a"),
        bg = Color.White, fur = Color.Black, light = Color.Gray,
        parts = setOf(Part.Spot),
    )

    @Test
    fun animal_has_reportsOnlyContainedParts() {
        assertTrue(animal.has(Part.Spot))
        assertFalse(animal.has(Part.Stripes))
    }

    @Test
    fun animal_defaults() {
        assertEquals(animal.fur, animal.accent)
        assertEquals(PINK, animal.inner)
        assertNull(animal.earColor)
        assertNull(animal.arm)
        assertNull(animal.ear)
        assertEquals(Nose.None, animal.nose)
        assertFalse(animal.muzzle)
        assertFalse(animal.tall)
        assertFalse(animal.small)
        val plain = Animal("i", "n", emptyList(), Color.White, Color.Black, Color.Gray)
        assertTrue(plain.parts.isEmpty())
    }

    @Test
    fun rating_defaults_andCopy() {
        val r = Rating()
        assertFalse(r.isCute)
        assertFalse(r.hasHeart)
        assertNull(r.nickname)
        assertEquals("Mimi", r.copy(nickname = "Mimi").nickname)
    }

    @Test
    fun greeting_displayName_prefersNickname() {
        val greeting = Greeting(animal, "hi", hasHeart = false, nickname = "Mimi")
        assertEquals("Mimi", greeting.displayName)
    }

    @Test
    fun greeting_displayName_fallsBackToAnimalName() {
        val g = Greeting(animal, "hi", hasHeart = true)
        assertEquals("Tiername", g.displayName)
        assertFalse(g.asksForName)
        assertFalse(g.longsForGesture)
        assertNull(g.nickname)
    }

    @Test
    fun longing_isThreeDays_andMessagesAreValid() {
        assertEquals(TimeUnit.DAYS.toMillis(3), Longing.AFTER_MILLIS)
        assertTrue(Longing.MESSAGES.isNotEmpty())
        Longing.MESSAGES.forEach { assertTrue(it, Validation.message(it) != null) }
    }

    @Test
    fun nickname_constants() {
        assertEquals(20, Nickname.MAX_LENGTH)
        assertEquals(3, Nickname.FIRST_PROMPT_AFTER)
        assertEquals(5, Nickname.PROMPT_INTERVAL)
    }

    @Test
    fun nickname_otherNonAllowedCategories() {
        // Format-Zeichen ausser ZWJ, Symbol ausser Emoji-Kategorie
        assertEquals(
            Nickname.Result.Invalid(Nickname.Error.InvalidCharacters),
            Nickname.validate("a​b"),
        )
        assertEquals(
            Nickname.Result.Invalid(Nickname.Error.InvalidCharacters),
            Nickname.validate("a+b"),
        )
        assertEquals(
            Nickname.Result.Invalid(Nickname.Error.InvalidCharacters),
            Nickname.validate("a\u0080b"),
        )
    }

    @Test
    fun animals_haveUniqueIds_andNonBlankContent() {
        assertTrue(ANIMALS.isNotEmpty())
        assertEquals(ANIMALS.size, ANIMALS.map { it.id }.toSet().size)
        ANIMALS.forEach {
            assertTrue(it.id, it.id.isNotBlank() && it.name.isNotBlank())
            assertTrue(it.id, it.lines.isNotEmpty())
        }
        assertTrue(GENERIC_LINES.isNotEmpty())
    }

    @Test
    fun greetings_coverEveryAnimal_andAreValid() {
        assertEquals(ANIMALS.map { it.id }.toSet(), GREETINGS.keys)
        GREETINGS.forEach { (id, messages) ->
            assertTrue(id, messages.isNotEmpty())
            messages.forEach { assertTrue("$id: $it", Validation.message(it) != null) }
        }
    }

    @Test
    fun validation_message_andIsKnownAnimal() {
        assertEquals("ok", Validation.message(" ok "))
        assertNull(Validation.message(null))
        assertNull(Validation.message("a".repeat(Validation.MAX_MESSAGE + 1)))
        assertEquals(
            "a".repeat(Validation.MAX_MESSAGE),
            Validation.message("a".repeat(Validation.MAX_MESSAGE)),
        )
        assertTrue(Validation.isKnownAnimal("a", setOf("a")))
        assertFalse(Validation.isKnownAnimal("b", setOf("a")))
        assertFalse(Validation.isKnownAnimal(null, setOf("a")))
    }
}
