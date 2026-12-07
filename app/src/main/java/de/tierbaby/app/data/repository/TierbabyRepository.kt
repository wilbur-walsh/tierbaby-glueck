package de.tierbaby.app.data.repository

import de.tierbaby.app.data.model.Animal
import de.tierbaby.app.data.model.LineBook
import de.tierbaby.app.data.model.Nickname
import de.tierbaby.app.data.model.Rating
import kotlinx.coroutines.flow.Flow

/** Einziger Zugang der Kartenstapel-UI zu den App-Daten. */
interface TierbabyRepository {
    /** Alle Tierbabys; liegen im Speicher und sind sofort verfügbar. */
    val animals: List<Animal>

    /** Sprüche aus dem Katalog: gelten, bis die Datenbank geladen ist. */
    val defaultLines: LineBook

    /** Sprüche aus der Datenbank, nach Tier-ID gruppiert (null = passt zu allen). */
    fun getLinesStream(): Flow<LineBook>

    /** Wie viele Tierbabys insgesamt angeschaut wurden. */
    fun getSeenCountStream(): Flow<Long>

    /** Bewertungen nach Tier-ID; Tiere ohne Eintrag sind unbewertet. */
    fun getRatingsStream(): Flow<Map<String, Rating>>

    /** Zählt ein angezeigtes Tierbaby. */
    suspend fun recordSeen()

    /**
     * Markiert ein Tierbaby als süß: es meldet sich täglich. Gibt true zurück, wenn es
     * gespeichert ist; false bei unbekannter ID oder Datenbankfehler.
     */
    suspend fun markCute(animalId: String): Boolean

    /**
     * Meldet ein Tierbaby von der täglichen Nachricht ab. Gibt true zurück, wenn es
     * gespeichert ist; false bei unbekannter ID oder Datenbankfehler.
     */
    suspend fun unmarkCute(animalId: String): Boolean

    /**
     * Löscht alle Nutzerdaten: Bewertungen, Herzen und den Zähler. Gibt true zurück, wenn
     * gelöscht wurde; bei false zeigen die Streams wieder den tatsächlichen Stand der Datenbank.
     */
    suspend fun resetAll(): Boolean

    /**
     * Gibt einem Tierbaby einen Namen. Die Eingabe wird geprüft; nur gültige Namen werden
     * gespeichert. Gibt das Prüfergebnis zurück.
     */
    suspend fun setNickname(animalId: String, name: String): Nickname.Result

    /** Merkt sich eine liebe Geste. Nur für Tierbabys mit Namen, sonst ignoriert. */
    suspend fun recordGesture(animalId: String)

    /** Nach einem Namen für dieses Tierbaby nicht mehr fragen. */
    suspend fun muteNamePrompt(animalId: String)

    /**
     * Schenkt einem Tierbaby ein Herz: seine Augen funkeln. Gibt true zurück, wenn es
     * gespeichert ist; false bei unbekannter ID oder Datenbankfehler.
     */
    suspend fun giveHeart(animalId: String): Boolean
}
