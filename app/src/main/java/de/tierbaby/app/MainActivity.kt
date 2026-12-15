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

    /**
     * Wunsch aus einer Push-Nachricht, bis die Oberfläche ihn übernommen hat. Bis dahin
     * übersteht er auch einen Neuaufbau der Activity ([onSaveInstanceState]).
     */
    private var launchRequest by mutableStateOf<LaunchRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            handle(intent)
        } else {
            // Neuaufbau (z. B. Formatwechsel beim Entsperren): Den Start-Intent nicht noch
            // einmal lesen, aber einen Wunsch übernehmen, der noch nicht angezeigt wurde.
            // Bereits angezeigte Wünsche liegen nicht mehr hier, sondern im ViewModel.
            launchRequest = restoreLaunchRequest(savedInstanceState)
        }
        addOnNewIntentListener {
            setIntent(it)
            handle(it)
        }
        setContent {
            MaterialTheme {
                DeckRoute(
                    launchRequest = launchRequest,
                    onLaunchRequestHandled = { launchRequest = null },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        launchRequest?.let { saveLaunchRequest(outState, it) }
    }

    private fun handle(intent: Intent?) {
        if (intent == null) return
        // Aus „Zuletzt verwendet“ frisch gestartet: Android wiederholt dann den Aufruf, mit
        // dem die App einst geöffnet wurde. Dieser Gruß ist alt – nicht erneut zeigen und
        // vor allem die aktuelle, ungelesene Push-Nachricht nicht wegräumen.
        if (isReplayFromHistory(intent.flags)) return
        // Erst prüfen, woher der Aufruf kommt, dann lesen: Extras fremder Apps (am
        // öffentlichen Eingang) werden gar nicht erst entpackt, ein präpariertes Paket
        // kann die App so nicht abstürzen lassen.
        val entry = intent.component?.className
        if (!isNotificationEntry(entry)) return
        launchRequest = parseLaunchRequest(
            entry = entry,
            animalId = intent.getStringExtra(EXTRA_ANIMAL_ID),
            kind = intent.getStringExtra(EXTRA_KIND),
            message = intent.getStringExtra(EXTRA_MESSAGE),
        ) ?: return
        // Die Push-Nachricht wird nicht mehr gebraucht, sobald die App sie aufgreift.
        (application as TierbabyApplication).container.greetingNotifier.cancelShown()
    }

    companion object {
        private const val EXTRA_ANIMAL_ID = "de.tierbaby.app.extra.ANIMAL_ID"
        private const val EXTRA_KIND = "de.tierbaby.app.extra.KIND"
        private const val EXTRA_MESSAGE = "de.tierbaby.app.extra.MESSAGE"
        private const val KIND_NAME_PROMPT = "name_prompt"
        private const val KIND_SHOW_ANIMAL = "show_animal"
        private const val STATE_ANIMAL_ID = "pendingLaunchAnimalId"
        private const val STATE_KIND = "pendingLaunchKind"
        private const val STATE_MESSAGE = "pendingLaunchMessage"

        /** Nicht exportierter Eingang (activity-alias im Manifest), nur für Push-Nachrichten. */
        internal const val NOTIFICATION_ENTRY = "de.tierbaby.app.NotificationLaunch"

        /** Längste Nachricht, die angezeigt wird; die eigenen Texte sind deutlich kürzer. */
        internal const val MAX_MESSAGE_LENGTH = 400

        /** Wiederholter Start-Aufruf aus „Zuletzt verwendet“, kein frisches Antippen. */
        internal fun isReplayFromHistory(flags: Int): Boolean =
            flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0

        /** Nur der nicht exportierte Eingang der eigenen Push-Nachrichten zählt. */
        internal fun isNotificationEntry(entry: String?): Boolean = entry == NOTIFICATION_ENTRY

        /**
         * Liest den Wunsch aus einer Push-Nachricht. Nur Aufrufe über [NOTIFICATION_ENTRY]
         * zählen: Den Eingang erreicht nur die App selbst. Dieselben Extras von einer fremden
         * App am normalen Eingang werden ignoriert, die App startet dann ganz normal.
         * Eine leere oder zu lange Nachricht wird verworfen; das Tierbaby kommt trotzdem.
         */
        internal fun parseLaunchRequest(
            entry: String?,
            animalId: String?,
            kind: String?,
            message: String? = null,
        ): LaunchRequest? {
            if (!isNotificationEntry(entry) || animalId.isNullOrBlank()) return null
            val text = message?.trim()
                ?.takeIf { it.isNotEmpty() && it.length <= MAX_MESSAGE_LENGTH }
            return when (kind) {
                KIND_NAME_PROMPT -> LaunchRequest.NamePrompt(animalId, text)
                KIND_SHOW_ANIMAL -> LaunchRequest.ShowAnimal(animalId, text)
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
                        putExtra(EXTRA_KIND, kindOf(request))
                        request.message?.let { putExtra(EXTRA_MESSAGE, it) }
                    }
                }
        }

        /** Legt einen noch nicht angezeigten Wunsch im gespeicherten Zustand ab. */
        internal fun saveLaunchRequest(outState: Bundle, request: LaunchRequest) {
            outState.putString(STATE_ANIMAL_ID, request.animalId)
            outState.putString(STATE_KIND, kindOf(request))
            outState.putString(STATE_MESSAGE, request.message)
        }

        /**
         * Holt den Wunsch aus dem gespeicherten Zustand zurück, sonst null. Geprüft wird wie
         * bei der Push-Nachricht selbst (leere oder zu lange Nachricht wird verworfen).
         */
        internal fun restoreLaunchRequest(savedState: Bundle?): LaunchRequest? {
            if (savedState == null) return null
            return parseLaunchRequest(
                entry = NOTIFICATION_ENTRY,
                animalId = savedState.getString(STATE_ANIMAL_ID),
                kind = savedState.getString(STATE_KIND),
                message = savedState.getString(STATE_MESSAGE),
            )
        }

        private fun kindOf(request: LaunchRequest): String = when (request) {
            is LaunchRequest.NamePrompt -> KIND_NAME_PROMPT
            is LaunchRequest.ShowAnimal -> KIND_SHOW_ANIMAL
        }
    }
}
