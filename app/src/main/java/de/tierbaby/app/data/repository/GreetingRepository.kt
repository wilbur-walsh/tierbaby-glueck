package de.tierbaby.app.data.repository

import de.tierbaby.app.data.model.Greeting

/** Liefert die tägliche Nachricht eines süß bewerteten Tierbabys. */
interface GreetingRepository {
    /**
     * Wählt ein Tierbaby und eine seiner Nachrichten aus und merkt sich die Wahl.
     * Gibt null zurück, wenn noch kein Tierbaby als süß bewertet wurde.
     */
    suspend fun pickDailyGreeting(nowMillis: Long): Greeting?
}
