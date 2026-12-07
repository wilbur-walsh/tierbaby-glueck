package de.tierbaby.app.domain

import de.tierbaby.app.data.repository.TierbabyRepository
import de.tierbaby.app.notification.GreetingNotifier
import de.tierbaby.app.notification.GreetingScheduler
import kotlinx.coroutines.flow.first

/**
 * Meldet ein Tierbaby von der täglichen Nachricht ab. Gilt es danach für kein Tier mehr,
 * wird auch die tägliche Arbeit beendet: es läuft nichts mehr im Hintergrund.
 *
 * Wird vom Knopf „Nicht mehr melden“ in der Push-Nachricht ausgelöst.
 */
class StopGreetingsUseCase(
    private val repository: TierbabyRepository,
    private val scheduler: GreetingScheduler,
    private val notifier: GreetingNotifier,
) {
    suspend operator fun invoke(animalId: String) {
        val stopped = repository.unmarkCute(animalId)
        notifier.cancelShown()
        // Nicht gespeichert: Dann ist auch der Stand der anderen unsicher. Die tägliche Arbeit
        // bleibt; sie endet von selbst, sobald kein süßes Tierbaby mehr da ist.
        if (!stopped) return
        val anyCuteLeft = repository.getRatingsStream().first().values.any { it.isCute }
        if (!anyCuteLeft) scheduler.cancelDaily()
    }
}
