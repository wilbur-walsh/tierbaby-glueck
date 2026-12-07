package de.tierbaby.app

import android.app.Application
import androidx.work.Configuration
import de.tierbaby.app.di.AppContainer

/**
 * Hält den DI-Container. WorkManager wird bei Bedarf initialisiert (nicht beim App-Start)
 * und bekommt hier seine Worker-Factory.
 */
class TierbabyApplication : Application(), Configuration.Provider {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(container.workerFactory)
            .build()
}
