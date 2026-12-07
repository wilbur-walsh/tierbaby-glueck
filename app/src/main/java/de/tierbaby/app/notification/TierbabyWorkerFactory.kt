package de.tierbaby.app.notification

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import de.tierbaby.app.data.repository.GreetingRepository
import java.time.ZonedDateTime

/** Konstruktor-Injektion für Worker (manuelle DI statt Hilt). */
class TierbabyWorkerFactory(
    private val greetingRepository: () -> GreetingRepository,
    private val notifier: () -> GreetingNotifier,
    private val scheduler: () -> GreetingScheduler,
    private val timePicker: () -> GreetingTimePicker,
    private val now: () -> ZonedDateTime = { ZonedDateTime.now() },
) : WorkerFactory() {

    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? = when (workerClassName) {
        DailyGreetingWorker::class.java.name -> DailyGreetingWorker(
            context = appContext,
            params = workerParameters,
            greetingRepository = greetingRepository(),
            notifier = notifier(),
            scheduler = scheduler(),
            timePicker = timePicker(),
            now = now,
        )
        else -> null // Standardverhalten von WorkManager
    }
}
