package de.tierbaby.app.data.repository

import de.tierbaby.app.data.model.Greeting

/** Liefert die tägliche Nachricht eines süß bewerteten Tierbabys. */
interface GreetingRepository {
    /**
     * Wählt ein Tierbaby und eine seiner Nachrichten aus. Gespeichert wird noch nichts:
     * Erst [markGreeted] nach dem Anzeigen zählt die Nachricht als gesendet.
     * Gibt null zurück, wenn kein süß bewertetes Tierbaby eine Nachricht hat: Dann gibt es
     * nichts mehr zu senden.
     *
     * Wirft eine Exception, wenn die Datenbank nicht lesbar ist. Das ist vorübergehend und
     * darf nicht mit „nichts zu senden“ verwechselt werden, sonst endet die tägliche Kette.
     */
    suspend fun pickDailyGreeting(nowMillis: Long): Greeting?

    /**
     * Merkt sich, dass [greeting] angezeigt wurde: wer dran war, welche Nachricht, ob nach
     * dem Namen gefragt wurde. Wirft eine Exception, wenn die Datenbank nicht beschreibbar ist.
     */
    suspend fun markGreeted(greeting: Greeting, nowMillis: Long)
}
