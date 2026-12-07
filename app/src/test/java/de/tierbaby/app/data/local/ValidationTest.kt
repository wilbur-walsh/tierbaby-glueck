package de.tierbaby.app.data.local

import de.tierbaby.app.data.model.ANIMALS
import de.tierbaby.app.data.model.GENERIC_LINES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidationTest {
    @Test fun trimsWhitespace() = assertEquals("Hallo", Validation.line("  Hallo \n"))
    @Test fun rejectsNull() = assertNull(Validation.line(null))
    @Test fun rejectsBlank() = assertNull(Validation.line("   "))
    @Test fun acceptsMaxLength() = assertNotNull(Validation.line("a".repeat(Validation.MAX_LINE)))
    @Test fun rejectsTooLong() = assertNull(Validation.line("a".repeat(Validation.MAX_LINE + 1)))
    @Test fun rejectsControlCharacters() = assertNull(Validation.line("Hal\u0000lo"))

    @Test
    fun everyCatalogLine_isValid() {
        val all = ANIMALS.flatMap { it.lines } + GENERIC_LINES
        all.forEach { assertNotNull(it, Validation.line(it)) }
    }

    @Test
    fun catalogIds_areUnique() = assertEquals(ANIMALS.size, ANIMALS.map { it.id }.toSet().size)
}
