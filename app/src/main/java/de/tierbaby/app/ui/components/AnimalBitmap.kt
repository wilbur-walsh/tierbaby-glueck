package de.tierbaby.app.ui.components

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import de.tierbaby.app.data.model.Animal

/**
 * Zeichnet ein Tierbaby in ein quadratisches Bitmap, z. B. für Benachrichtigungen.
 * Nutzt dieselbe Zeichnung wie die App; läuft auch außerhalb des Main-Threads.
 */
fun renderAnimalBitmap(animal: Animal, sizePx: Int, hasHeart: Boolean, density: Float): Bitmap {
    val px = sizePx.coerceIn(48, 1024)
    val image = ImageBitmap(px, px)
    val size = Size(px.toFloat(), px.toFloat())
    CanvasDrawScope().draw(Density(density), LayoutDirection.Ltr, Canvas(image), size) {
        drawRect(animal.bg)
        // Zeichenraster ist 300 × 310: mit Rand mittig einpassen
        val h = px * 0.9f
        val w = h * 300f / 310f
        inset(horizontal = (px - w) / 2f, vertical = (px - h) / 2f) {
            val sparkle = if (hasHeart) STILL_SPARKLE else null
            drawAnimal(animal, breathe = 0f, blink = 1f, sparkle = sparkle)
        }
    }
    return image.asAndroidBitmap()
}

/** Funkel-Phase für Standbilder (Stern gut sichtbar). */
private const val STILL_SPARKLE = 0.25f
