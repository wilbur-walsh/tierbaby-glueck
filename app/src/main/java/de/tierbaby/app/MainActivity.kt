package de.tierbaby.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import de.tierbaby.app.ui.deck.DeckRoute

/** Einzige Activity der App. */
class MainActivity : ComponentActivity() {

    /** Wunsch aus einer Push-Nachricht; wird einmalig verarbeitet. */
    private var launchRequest by mutableStateOf<LaunchRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Nach einer Drehung nicht erneut verarbeiten: der Zustand liegt im ViewModel.
        if (savedInstanceState == null) handle(intent)
        addOnNewIntentListener { handle(it) }
        setContent {
            MaterialTheme {
                DeckRoute(
                    launchRequest = launchRequest,
                    onLaunchRequestHandled = { launchRequest = null },
                )
            }
        }
    }

    private fun handle(intent: Intent?) {
        if (intent == null) return
        launchRequest = parseLaunchRequest(
            entry = intent.component?.className,
            animalId = intent.getStringExtra(EXTRA_ANIMAL_ID),
            kind = intent.getStringExtra(EXTRA_KIND),
        ) ?: return
        // Die Push-Nachricht wird nicht mehr gebraucht, sobald die App sie aufgreift.
        (application as TierbabyApplication).container.greetingNotifier.cancelShown()
    }

    companion object {
        private const val EXTRA_ANIMAL_ID = "de.tierbaby.app.extra.ANIMAL_ID"
        private const val EXTRA_KIND = "de.tierbaby.app.extra.KIND"
        private const val KIND_NAME_PROMPT = "name_prompt"
        private const val KIND_SHOW_ANIMAL = "show_animal"

        /** Nicht exportierter Eingang (activity-alias im Manifest), nur für Push-Nachrichten. */
        internal const val NOTIFICATION_ENTRY = "de.tierbaby.app.NotificationLaunch"

        /**
         * Liest den Wunsch aus einer Push-Nachricht. Nur Aufrufe über [NOTIFICATION_ENTRY]
         * zählen: Den Eingang erreicht nur die App selbst. Dieselben Extras von einer fremden
         * App am normalen Eingang werden ignoriert, die App startet dann ganz normal.
         */
        internal fun parseLaunchRequest(
            entry: String?,
            animalId: String?,
            kind: String?,
        ): LaunchRequest? {
            if (entry != NOTIFICATION_ENTRY || animalId == null) return null
            return when (kind) {
                KIND_NAME_PROMPT -> LaunchRequest.NamePrompt(animalId)
                KIND_SHOW_ANIMAL -> LaunchRequest.ShowAnimal(animalId)
                else -> null
            }
        }

        /** Öffnet die App, optional mit einem [request] aus einer Push-Nachricht. */
        fun intent(context: Context, request: LaunchRequest? = null): Intent {
            val target = if (request == null) {
                Intent(context, MainActivity::class.java)
            } else {
                Intent().setClassName(context, NOTIFICATION_ENTRY)
            }
            return target
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .apply {
                    if (request != null) {
                        putExtra(EXTRA_ANIMAL_ID, request.animalId)
                        val kind = when (request) {
                            is LaunchRequest.NamePrompt -> KIND_NAME_PROMPT
                            is LaunchRequest.ShowAnimal -> KIND_SHOW_ANIMAL
                        }
                        putExtra(EXTRA_KIND, kind)
                    }
                }
        }
    }
}
