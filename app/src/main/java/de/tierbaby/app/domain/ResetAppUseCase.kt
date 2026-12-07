package de.tierbaby.app.domain

import de.tierbaby.app.data.repository.TierbabyRepository
import de.tierbaby.app.notification.GreetingNotifier
import de.tierbaby.app.notification.GreetingScheduler
import kotlinx.coroutines.flow.first

/**
 * Setzt die App in den Ursprungszustand: keine Bewertungen, keine Herzen, Zähler auf 0,
 * keine geplante und keine angezeigte Push-Nachricht.
 */
class ResetAppUseCase(
    private val repository: TierbabyRepository,
    private val scheduler: GreetingScheduler,
    private val notifier: GreetingNotifier,
) {
    /** Gibt true zurück, wenn gelöscht wurde. */
    suspend operator fun invoke(): Boolean {
        // Erst den Hintergrund stoppen, dann die Daten löschen
        scheduler.cancelDaily()
        notifier.cancelShown()
        val deleted = repository.resetAll()
        if (!deleted) {
            // Nicht gelöscht: Die süßen Tierbabys sind noch da und melden sich weiter.
            val anyCute = repository.getRatingsStream().first().values.any { it.isCute }
            if (anyCute) scheduler.scheduleDaily()
        }
        return deleted
    }
}
