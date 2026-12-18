package de.tierbaby.app.ui.deck

import androidx.compose.runtime.Immutable
import de.tierbaby.app.data.model.Animal

/** Alles, was der Bildschirm anzeigt: ein einziger, unveränderlicher Zustand. */
@Immutable
data class DeckUiState(
    val topCard: CardUiState,
    val underCard: CardUiState,
    val seenCount: Long,
    /** Offener Namensdialog, sonst null. */
    val namePrompt: NamePromptUiState? = null,
    /** Mindestens ein Tierbaby ist süß bewertet, will sich also per Push melden. */
    val hasCuteAnimals: Boolean = false,
    /** Gerade süß bewertet und noch rückgängig zu machen; sonst null. */
    val cuteUndo: CuteUndoUiState? = null,
)

/**
 * Angebot „Rückgängig“ nach dem Süßen. [id] ist eindeutig pro Süßen, damit die Leiste
 * für jedes neue Süßen neu erscheint, auch beim selben Tierbaby.
 */
@Immutable
data class CuteUndoUiState(val id: Long, val animal: Animal)

/** Hinweis, dass Benachrichtigungen aus sind; null, wenn er nicht gezeigt wird. */
@Immutable
data class NotificationHintActions(
    val onEnable: () -> Unit,
    val onDismiss: () -> Unit,
)

@Immutable
data class CardUiState(
    /** Eindeutig pro gezogener Karte, auch wenn dasselbe Tier später wiederkommt. */
    val key: Long,
    val animal: Animal,
    val line: String,
    /** Als süß bewertet: schreibt ab und zu eine Push-Nachricht. */
    val isCute: Boolean = false,
    /** Hat ein Herz bekommen: die Augen funkeln. */
    val hasHeart: Boolean = false,
    /** Vom Nutzer vergebener Name. */
    val nickname: String? = null,
    /** Mögliche liebe Gesten; leer, solange das Tierbaby keinen Namen hat. */
    val gestures: List<Gesture> = emptyList(),
    /**
     * Text der angetippten Push-Nachricht, zum Nachlesen auf der Karte; sonst null.
     * Bleibt, bis die Karte weggewischt wird.
     */
    val letter: String? = null,
)

/** Der Namensdialog: erst die Frage, nach „Nein danke“ die Wahl, ob später erneut gefragt wird. */
@Immutable
data class NamePromptUiState(
    val animal: Animal,
    val hasHeart: Boolean,
    val step: NamePromptStep = NamePromptStep.AskForName,
)

enum class NamePromptStep { AskForName, Declined }

/** In welche Richtung eine Karte weggewischt wurde. Rechts = süß. */
enum class SwipeDirection { Left, Right }
