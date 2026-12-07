package de.tierbaby.app.notification

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import de.tierbaby.app.data.repository.GreetingRepository
import java.time.ZonedDateTime

/**
 * Ein Glied der täglichen Kette: Ein süß bewertetes Tierbaby meldet sich, danach wird
 * der nächste Tag zu einer neuen Zufallszeit geplant.
 */
private const val TAG = "DailyGreetingWorker"

class DailyGreetingWorker(
    context: Context,
    params: WorkerParameters,
    private val greetingRepository: GreetingRepository,
    private val notifier: GreetingNotifier,
    private val scheduler: GreetingScheduler,
    private val timePicker: GreetingTimePicker,
    private val now: () -> ZonedDateTime,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val current = now()

        // Android kann Aufträge verschieben (z. B. bei niedrigem Akku). Nachts wird nie
        // gesendet: dann neu auslosen, im nächsten erlaubten Zeitfenster.
        if (!timePicker.isWithinWindow(current)) {
            scheduler.scheduleNext(greetedToday = false)
            return Result.success()
        }

        // Ohne Erlaubnis nichts auswählen und nichts rendern, aber morgen erneut versuchen,
        // falls die Erlaubnis inzwischen erteilt wurde.
        if (notifier.canPost()) {
            val greeting = greetingRepository.pickDailyGreeting(current.toInstant().toEpochMilli())
                // Kein süßes Tierbaby mehr (oder Datenbank nicht lesbar): Die Kette endet hier.
                ?: return Result.success()
            try {
                notifier.post(greeting)
            } catch (e: RuntimeException) {
                // Eine fehlgeschlagene Nachricht darf die tägliche Kette nicht beenden.
                Log.w(TAG, "Push-Nachricht konnte nicht angezeigt werden", e)
            }
        }
        scheduler.scheduleNext(greetedToday = true)
        return Result.success()
    }
}
