package de.tierbaby.app.notification

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.ZonedDateTime

/** Plant die tägliche Nachricht. Als Interface, damit ViewModel und Worker testbar bleiben. */
interface GreetingScheduler {
    /** Stellt sicher, dass eine Nachricht geplant ist. Mehrfacher Aufruf ist harmlos. */
    fun scheduleDaily()

    /** Plant die nächste Nachricht zu einer neuen Zufallszeit; wird vom Worker aufgerufen. */
    fun scheduleNext(greetedToday: Boolean)

    /** Beendet die tägliche Nachricht. */
    fun cancelDaily()
}

/**
 * Eine Kette einzelner WorkManager-Aufträge statt periodischer Arbeit: Nur so bekommt jeder Tag
 * eine eigene Zufallszeit. Jeder Auftrag plant am Ende den nächsten.
 *
 * Akkuschonend: keine exakten Wecker, kein Dauerdienst, ein Auftrag pro Tag, nicht bei
 * niedrigem Akku. Android darf die Ausführung leicht verschieben, um Aufgaben zu bündeln.
 */
class WorkManagerGreetingScheduler(
    private val context: Context,
    private val timePicker: GreetingTimePicker,
    private val now: () -> ZonedDateTime = { ZonedDateTime.now() },
) : GreetingScheduler {

    private val workManager get() = WorkManager.getInstance(context)

    override fun scheduleDaily() {
        cancelLegacyWork()
        // KEEP: ein bereits geplanter Auftrag bleibt, es entsteht nie ein zweiter.
        enqueue(greetedToday = false, policy = ExistingWorkPolicy.KEEP)
    }

    override fun scheduleNext(greetedToday: Boolean) {
        // Der laufende Auftrag hat denselben Namen: APPEND_OR_REPLACE hängt den nächsten an,
        // statt den laufenden abzubrechen.
        enqueue(greetedToday, ExistingWorkPolicy.APPEND_OR_REPLACE)
    }

    override fun cancelDaily() {
        cancelLegacyWork()
        workManager.cancelUniqueWork(WORK_NAME)
    }

    private fun enqueue(greetedToday: Boolean, policy: ExistingWorkPolicy) {
        val current = now()
        val at = timePicker.nextTime(current, greetedToday)
        val request = OneTimeWorkRequestBuilder<DailyGreetingWorker>()
            .setInitialDelay(Duration.between(current, at))
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .build()
        workManager.enqueueUniqueWork(WORK_NAME, policy, request)
    }

    /** Version 4 plante periodisch um 9 Uhr unter einem anderen Namen; der Plan wird ersetzt. */
    private fun cancelLegacyWork() {
        workManager.cancelUniqueWork(LEGACY_WORK_NAME)
    }

    private companion object {
        const val WORK_NAME = "greeting-random-time"
        const val LEGACY_WORK_NAME = "daily-greeting"
    }
}
