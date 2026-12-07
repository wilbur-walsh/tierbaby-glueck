package de.tierbaby.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class NicknameTest {

    private fun valid(input: String, expected: String = input) =
        assertEquals(Nickname.Result.Valid(expected), Nickname.validate(input))

    private fun invalid(input: String, error: Nickname.Error) =
        assertEquals(Nickname.Result.Invalid(error), Nickname.validate(input))

    @Test fun simpleName() = valid("Mausi")
    @Test fun umlautsAndAccents() = valid("Bärchen Zoë")
    @Test fun punctuation() = valid("Mr. Flausch-O'Hara")
    @Test fun digits() = valid("Kätzchen 2")
    @Test fun emoji() = valid("Mausi 💕")
    @Test fun combinedEmoji() = valid("Fam 👨‍👩‍👧")
    @Test fun trimsAndCollapsesSpaces() = valid("  Klein   Hase ", "Klein Hase")
    @Test fun exactlyMaxLength() = valid("a".repeat(Nickname.MAX_LENGTH))

    @Test fun empty() = invalid("", Nickname.Error.Empty)
    @Test fun onlySpaces() = invalid("    ", Nickname.Error.Empty)
    @Test fun tooLong() = invalid("a".repeat(Nickname.MAX_LENGTH + 1), Nickname.Error.TooLong)
    @Test fun emojisCountAsOneEach() = valid("💕".repeat(Nickname.MAX_LENGTH))
    @Test fun controlCharacter() = invalid("Mau\u0000si", Nickname.Error.InvalidCharacters)
    @Test fun markup() = invalid("<b>Mausi</b>", Nickname.Error.InvalidCharacters)
    @Test fun otherSymbols() = invalid("Mausi#1", Nickname.Error.InvalidCharacters)
}
