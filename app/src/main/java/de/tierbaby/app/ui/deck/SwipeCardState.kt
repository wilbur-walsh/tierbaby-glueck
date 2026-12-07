package de.tierbaby.app.ui.deck

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.foundation.MutatorMutex
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Reiner UI-Zustand einer wischbaren Karte (Position, Hüpfer, Sperre während des Wegfliegens).
 * Ein einfacher State Holder statt ViewModel, damit die Karte wiederverwendbar bleibt.
 */
@Stable
class SwipeCardState(
    private val thresholdPx: Float,
    private val liftPx: Float,
    private val hopPx: Float,
) {
    var offsetX by mutableFloatStateOf(0f)
        private set
    var offsetY by mutableFloatStateOf(0f)
        private set
    var hop by mutableFloatStateOf(0f)
        private set
    var isFlying by mutableStateOf(false)
        private set

    /** −1 … 1: wie weit die Karte nach links oder rechts gezogen ist. */
    val progress: Float get() = (offsetX / thresholdPx).coerceIn(-1f, 1f)

    fun drag(dx: Float, dy: Float) {
        if (isFlying) return
        offsetX += dx
        offsetY += dy
    }

    /** Nach dem Loslassen: true, wenn die Karte weit oder schnell genug gezogen wurde. */
    fun shouldFling(velocityX: Float, fastVelocityPx: Float, minFastDistancePx: Float): Boolean =
        abs(offsetX) > thresholdPx ||
            (abs(velocityX) > fastVelocityPx && abs(offsetX) > minFastDistancePx)

    val flingDirection: Float get() = sign(offsetX).takeIf { it != 0f } ?: 1f

    /** Lässt die Karte aus dem Bild fliegen; gibt false zurück, wenn schon eine fliegt. */
    suspend fun flyOut(direction: Float, distancePx: Float): Boolean {
        if (isFlying) return false
        isFlying = true
        coroutineScope {
            launch {
                val spec = tween<Float>(FLY_MS, easing = FastOutLinearInEasing)
                animate(offsetX, direction * distancePx, animationSpec = spec) { v, _ ->
                    offsetX = v
                }
            }
            launch {
                animate(offsetY, offsetY - liftPx, animationSpec = tween(FLY_MS)) { v, _ ->
                    offsetY = v
                }
            }
        }
        return true
    }

    suspend fun settle() = coroutineScope {
        val spec = spring<Float>(dampingRatio = 0.55f)
        launch { animate(offsetX, 0f, animationSpec = spec) { v, _ -> offsetX = v } }
        launch { animate(offsetY, 0f, animationSpec = spec) { v, _ -> offsetY = v } }
    }

    /** Nur ein Hüpfer zur Zeit: ein neuer bricht den laufenden ab, statt ihn zu überlagern. */
    private val hopMutex = MutatorMutex()

    /** Freudensprünge nach einer lieben Geste: einmal hoch, einmal etwas kleiner. */
    suspend fun celebrate() = hopMutex.mutate {
        for (height in floatArrayOf(hopPx * 1.8f, hopPx * 1.1f)) {
            animate(hop, -height, animationSpec = tween(150)) { v, _ -> hop = v }
            animate(-height, 0f, animationSpec = spring(dampingRatio = 0.5f)) { v, _ -> hop = v }
        }
    }

    suspend fun bounce() = hopMutex.mutate {
        animate(hop, -hopPx, animationSpec = tween(130)) { v, _ -> hop = v }
        animate(-hopPx, 0f, animationSpec = spring(dampingRatio = 0.4f)) { v, _ -> hop = v }
    }

    private companion object {
        const val FLY_MS = 340
    }
}

@Composable
fun rememberSwipeCardState(
    key: Any,
    thresholdPx: Float,
    liftPx: Float,
    hopPx: Float,
): SwipeCardState =
    remember(key, thresholdPx) { SwipeCardState(thresholdPx, liftPx, hopPx) }
