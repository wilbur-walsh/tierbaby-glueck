package de.tierbaby.app.notification

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import de.tierbaby.app.data.repository.GreetingRepository
import java.time.ZonedDateTime
import kotlinx.coroutines.CancellationException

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
        if (!timePicker.isWithinWindow(current)) return planNext(greetedToday = false)

        // Ohne Erlaubnis nichts auswählen und nichts rendern, aber morgen erneut versuchen,
        // falls die Erlaubnis inzwischen erteilt wurde.
        if (!notifier.canPost()) return planNext(greetedToday = true)

        val millis = current.toInstant().toEpochMilli()
        val greeting = try {
            greetingRepository.pickDailyGreeting(millis)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Datenbank gerade nicht lesbar: Die Kette läuft weiter, neuer Versuch später.
            Log.w(TAG, "Tägliche Nachricht konnte nicht ausgewählt werden", e)
            return planNext(greetedToday = false)
        }
            // Kein süßes Tierbaby mehr: Die Kette endet hier.
            ?: return Result.success()

        try {
            notifier.post(greeting)
        } catch (e: RuntimeException) {
            // Eine fehlgeschlagene Nachricht darf die tägliche Kette nicht beenden. Sie wird
            // nicht als gesendet gemerkt: Namensfrage und Reihenfolge gehen nicht verloren.
            Log.w(TAG, "Push-Nachricht konnte nicht angezeigt werden", e)
            return planNext(greetedToday = true)
        }
        try {
            greetingRepository.markGreeted(greeting, millis)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Angezeigt, aber nicht gemerkt: morgen ist schlimmstenfalls dasselbe Tier dran.
            Log.w(TAG, "Gesendete Nachricht konnte nicht gespeichert werden", e)
        }
        return planNext(greetedToday = true)
    }

    /** Plant das nächste Glied der Kette. */
    private fun planNext(greetedToday: Boolean): Result {
        // Während der Arbeit abgemeldet oder zurückgesetzt: Die Kette bleibt beendet.
        // scheduleNext würde sonst per APPEND_OR_REPLACE einen neuen Auftrag anlegen.
        if (isStopped) return Result.success()
        try {
            scheduler.scheduleNext(greetedToday)
        } catch (e: RuntimeException) {
            // Kein retry(): Der Auftrag liefe erneut und könnte zweimal senden. Die Kette
            // wird beim nächsten App-Start wieder angelegt (DeckViewModel).
            Log.w(TAG, "Nächste Nachricht konnte nicht geplant werden", e)
        }
        return Result.success()
    }
}
