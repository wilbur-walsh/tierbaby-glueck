package de.tierbaby.app.data.model

import androidx.compose.runtime.Immutable

/** Wie ein Tierbaby bewertet wurde. */
@Immutable
data class Rating(
    /** Nach rechts gewischt: meldet sich täglich per Push-Nachricht. */
    val isCute: Boolean = false,
    /** Hat ein Herz bekommen: die Augen funkeln. */
    val hasHeart: Boolean = false,
    /** Vom Nutzer vergebener Name, sonst null. */
    val nickname: String? = null,
)

/** Eine tägliche Nachricht von einem Tierbaby. */
data class Greeting(
    val animal: Animal,
    val message: String,
    val hasHeart: Boolean,
    val nickname: String? = null,
    /** Diese Nachricht fragt nach einem Namen. */
    val asksForName: Boolean = false,
    /** Diese Nachricht bittet um eine liebe Geste. */
    val longsForGesture: Boolean = false,
) {
    /** Eigener Name, falls vergeben, sonst der Tiername. */
    val displayName: String get() = nickname ?: animal.name
}
