package de.tierbaby.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale

/**
 * Das übliche Teilen-Symbol: drei Punkte, verbunden durch zwei Linien. Gezeichnet im
 * Raster 24 × 24 wie die Gesten-Symbole, damit kein Icon-Paket nötig ist.
 */
@Composable
fun ShareIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.minDimension / 24f
        scale(s, s, Offset.Zero) {
            drawLine(color, SHARE_LEFT, SHARE_TOP, strokeWidth = 2f, cap = StrokeCap.Round)
            drawLine(color, SHARE_LEFT, SHARE_BOTTOM, strokeWidth = 2f, cap = StrokeCap.Round)
            for (dot in SHARE_DOTS) drawCircle(color, radius = 3.2f, center = dot)
        }
    }
}

private val SHARE_TOP = Offset(17.5f, 5.5f)
private val SHARE_LEFT = Offset(6.5f, 12f)
private val SHARE_BOTTOM = Offset(17.5f, 18.5f)
private val SHARE_DOTS = listOf(SHARE_TOP, SHARE_LEFT, SHARE_BOTTOM)
