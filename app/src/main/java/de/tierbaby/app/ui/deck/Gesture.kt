package de.tierbaby.app.ui.deck

import androidx.annotation.StringRes
import de.tierbaby.app.R
import de.tierbaby.app.ui.components.GestureSymbol
import de.tierbaby.app.ui.components.JoySymbol

/**
 * Liebe Gesten für Tierbabys mit Namen. Angezeigt werden sie nur als Symbole;
 * [description] ist allein für Screenreader (Barrierefreiheit), nicht sichtbar.
 */
enum class Gesture(
    val symbol: GestureSymbol,
    @StringRes val description: Int,
    /** Welche Freudensymbole aufsteigen. */
    val joySymbols: List<JoySymbol>,
) {
    Pet(
        GestureSymbol.Hand,
        R.string.gesture_pet,
        listOf(JoySymbol.Heart, JoySymbol.Sparkle),
    ),
    Scratch(
        GestureSymbol.Paw,
        R.string.gesture_scratch,
        listOf(JoySymbol.Note, JoySymbol.Heart),
    ),
    SweetTalk(
        GestureSymbol.SpeechHeart,
        R.string.gesture_sweet_talk,
        listOf(JoySymbol.Heart, JoySymbol.Heart, JoySymbol.Sparkle),
    ),
    Treat(
        GestureSymbol.Cookie,
        R.string.gesture_treat,
        listOf(JoySymbol.Star, JoySymbol.Sparkle, JoySymbol.Heart),
    ),
    Cuddle(
        GestureSymbol.HugHeart,
        R.string.gesture_cuddle,
        listOf(JoySymbol.Heart),
    ),
}
