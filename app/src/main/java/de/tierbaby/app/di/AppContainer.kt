package de.tierbaby.app.di

import android.content.Context
import android.util.Log
import androidx.work.WorkerFactory
import de.tierbaby.app.data.local.SqliteRatingLocalDataSource
import de.tierbaby.app.data.local.SqliteSentenceLocalDataSource
import de.tierbaby.app.data.local.TierDb
import de.tierbaby.app.data.model.ANIMALS
import de.tierbaby.app.data.model.GENERIC_LINES
import de.tierbaby.app.data.model.GREETINGS
import de.tierbaby.app.data.repository.GreetingRepository
import de.tierbaby.app.data.repository.OfflineGreetingRepository
import de.tierbaby.app.data.repository.OfflineTierbabyRepository
import de.tierbaby.app.data.repository.TierbabyRepository
import de.tierbaby.app.domain.ResetAppUseCase
import de.tierbaby.app.domain.StopGreetingsUseCase
import de.tierbaby.app.notification.AndroidGreetingNotifier
import de.tierbaby.app.notification.GreetingNotifier
import de.tierbaby.app.notification.GreetingScheduler
import de.tierbaby.app.notification.GreetingTimePicker
import de.tierbaby.app.notification.TierbabyWorkerFactory
import de.tierbaby.app.notification.WorkManagerGreetingScheduler
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private const val TAG = "AppContainer"

/**
 * Manuelle Dependency Injection, an die Application gebunden.
 * Alles wird erst beim ersten Zugriff erzeugt (schneller Start) und dann geteilt.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    /**
     * Lebt so lange wie die App: für kurze Arbeit außerhalb eines Bildschirms, z. B. wenn
     * der Knopf in einer Push-Nachricht gedrückt wird.
     */
    val applicationScope: CoroutineScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default +
            CoroutineExceptionHandler { _, e -> Log.w(TAG, "Fehler im Hintergrund", e) },
    )

    private val database by lazy { TierDb(appContext, ANIMALS, GENERIC_LINES, GREETINGS) }
    private val ratingSource by lazy { SqliteRatingLocalDataSource(database) }

    val tierbabyRepository: TierbabyRepository by lazy {
        OfflineTierbabyRepository(
            animals = ANIMALS,
            genericLines = GENERIC_LINES,
            sentences = SqliteSentenceLocalDataSource(database),
            ratingSource = ratingSource,
            ioDispatcher = Dispatchers.IO,
        )
    }

    val greetingRepository: GreetingRepository by lazy {
        OfflineGreetingRepository(
            animals = ANIMALS,
            fallbackMessages = GREETINGS,
            ratingSource = ratingSource,
            ioDispatcher = Dispatchers.IO,
        )
    }

    private val greetingTimePicker by lazy { GreetingTimePicker() }

    val greetingScheduler: GreetingScheduler by lazy {
        WorkManagerGreetingScheduler(appContext, greetingTimePicker)
    }

    val greetingNotifier: GreetingNotifier by lazy { AndroidGreetingNotifier(appContext) }

    val stopGreetings: StopGreetingsUseCase by lazy {
        StopGreetingsUseCase(tierbabyRepository, greetingScheduler, greetingNotifier)
    }

    val resetApp: ResetAppUseCase by lazy {
        ResetAppUseCase(tierbabyRepository, greetingScheduler, greetingNotifier)
    }

    val workerFactory: WorkerFactory by lazy {
        TierbabyWorkerFactory(
            greetingRepository = { greetingRepository },
            notifier = { greetingNotifier },
            scheduler = { greetingScheduler },
            timePicker = { greetingTimePicker },
        )
    }
}
