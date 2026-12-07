package de.tierbaby.app.domain

import de.tierbaby.app.data.repository.TierbabyRepository
import de.tierbaby.app.notification.GreetingNotifier
import de.tierbaby.app.notification.GreetingScheduler

/**
 * Setzt die App in den Ursprungszustand: keine Bewertungen, keine Herzen, Zähler auf 0,
 * keine geplante und keine angezeigte Push-Nachricht.
 */
class ResetAppUseCase(
    private val repository: TierbabyRepository,
    private val scheduler: GreetingScheduler,
    private val notifier: GreetingNotifier,
) {
    suspend operator fun invoke() {
        // Erst den Hintergrund stoppen, dann die Daten löschen
        scheduler.cancelDaily()
        notifier.cancelShown()
        repository.resetAll()
    }
}
