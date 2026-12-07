package de.tierbaby.app.ui.deck

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import de.tierbaby.app.ui.components.JoySymbol

/**
 * Reiner UI-Zustand der Freude nach einer Geste: Fortschritt der Animation und welche
 * Symbole aufsteigen. Wird nur beim Zeichnen gelesen.
 */
@Stable
class JoyState {
    private val animation = Animatable(0f)

    var symbols by mutableStateOf<List<JoySymbol>>(emptyList())
        private set

    /** Verlauf 0…1; 0 = keine Freude sichtbar. */
    val progress: Float get() = animation.value

    /** Wie stark das Tierbaby gerade lacht (0…1). */
    val laugh: Float
        get() {
            val p = animation.value
            return when {
                p <= 0f || p >= 1f -> 0f
                p > FADE_FROM -> (1f - p) / (1f - FADE_FROM)
                else -> 1f
            }
        }

    /** Startet die Freude neu, auch wenn gerade schon eine läuft. */
    suspend fun play(gesture: Gesture) {
        symbols = gesture.joySymbols
        animation.snapTo(0.001f)
        animation.animateTo(1f, tween(DURATION_MS, easing = LinearEasing))
        animation.snapTo(0f)
    }

    private companion object {
        const val DURATION_MS = 1800
        const val FADE_FROM = 0.8f
    }
}

@Composable
fun rememberJoyState(key: Any): JoyState = remember(key) { JoyState() }
