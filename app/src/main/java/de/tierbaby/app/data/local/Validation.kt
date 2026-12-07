package de.tierbaby.app.data.local

/** Prüft alle Texte und IDs, bevor sie gespeichert oder angezeigt werden. */
object Validation {
    /** Höchstlänge der Sprüche auf den Karten. */
    const val MAX_LINE = 140

    /** Höchstlänge der Push-Nachrichten. */
    const val MAX_MESSAGE = 200

    /** Bereinigter Kartenspruch oder null, wenn er ungültig ist. */
    fun line(raw: String?): String? = text(raw, MAX_LINE)

    /** Bereinigte Push-Nachricht oder null, wenn sie ungültig ist. */
    fun message(raw: String?): String? = text(raw, MAX_MESSAGE)

    /** true, wenn [id] eines der bekannten Tierbabys ist. */
    fun isKnownAnimal(id: String?, knownIds: Set<String>): Boolean = id != null && id in knownIds

    private fun text(raw: String?, max: Int): String? {
        val t = raw?.trim() ?: return null
        if (t.isEmpty() || t.length > max) return null
        if (t.any { it.isISOControl() }) return null
        return t
    }
}
