package de.tierbaby.app.data.model

import java.util.concurrent.TimeUnit

/** Regeln für selbst vergebene Namen. Gilt in der Eingabe und beim Speichern. */
object Nickname {
    const val MAX_LENGTH = 20

    /** Ab der wievielten Push-Nachricht zum ersten Mal nach einem Namen gefragt wird. */
    const val FIRST_PROMPT_AFTER = 3

    /** Nach einem „Nein danke“: so viele Nachrichten später wird erneut gefragt. */
    const val PROMPT_INTERVAL = 5

    /**
     * So lange nach seiner ersten Nachricht ist die erste Namensfrage fällig, auch wenn es
     * bei vielen süßen Tierbabys reihum noch nicht seine 3. Nachricht wäre.
     */
    val FIRST_PROMPT_MAX_WAIT_MILLIS: Long = TimeUnit.DAYS.toMillis(7)

    enum class Error { Empty, TooLong, InvalidCharacters }

    sealed interface Result {
        data class Valid(val name: String) : Result
        data class Invalid(val error: Error) : Result
    }

    /**
     * Prüft eine Eingabe. Erlaubt: Buchstaben aller Sprachen, Ziffern, Leerzeichen,
     * `- ' .` und Emojis. Mehrfache Leerzeichen werden zusammengefasst.
     */
    fun validate(raw: String): Result {
        val name = raw.trim().replace(WHITESPACE, " ")
        if (name.isEmpty()) return Result.Invalid(Error.Empty)
        if (name.codePointCount(0, name.length) > MAX_LENGTH) return Result.Invalid(Error.TooLong)
        val allowed = name.codePoints().allMatch(::isAllowed)
        return if (allowed) Result.Valid(name) else Result.Invalid(Error.InvalidCharacters)
    }

    private fun isAllowed(codePoint: Int): Boolean {
        if (Character.isLetterOrDigit(codePoint)) return true
        if (codePoint < ASCII_END && codePoint.toChar() in PUNCTUATION) return true
        return when (Character.getType(codePoint).toByte()) {
            Character.NON_SPACING_MARK, // Akzente, Emoji-Varianten (U+FE0F)
            Character.COMBINING_SPACING_MARK,
            Character.OTHER_SYMBOL, // Emojis
            -> true
            Character.FORMAT -> codePoint == ZERO_WIDTH_JOINER // zusammengesetzte Emojis
            else -> false
        }
    }

    private val WHITESPACE = Regex("\\s+")
    private const val PUNCTUATION = " -'."
    private const val ZERO_WIDTH_JOINER = 0x200D
    private const val ASCII_END = 0x80
}
