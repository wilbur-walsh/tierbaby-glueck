package de.tierbaby.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Die Symbole der Gesten, gezeichnet im Raster 24 × 24. */
enum class GestureSymbol { Hand, Paw, SpeechHeart, Cookie, HugHeart }

@Composable
fun GestureIcon(symbol: GestureSymbol, background: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.minDimension / 24f
        scale(s, s, Offset.Zero) {
            when (symbol) {
                GestureSymbol.Hand -> drawHand()
                GestureSymbol.Paw -> {
                    drawPaw()
                    line(SCRATCH_LINES, ROSE, 1.6f)
                }
                GestureSymbol.SpeechHeart -> {
                    fill(SPEECH_BUBBLE, VIOLET)
                    translate(12f, 9.6f) {
                        scale(4.2f, 4.2f, Offset.Zero) { drawPath(UNIT_HEART, Color.White) }
                    }
                }
                GestureSymbol.Cookie -> {
                    drawCircle(COOKIE, 9f, Offset(12f, 12.5f))
                    drawCircle(background, 3.6f, Offset(19.5f, 5.5f)) // angebissen
                    for (o in CHIPS) drawCircle(CHIP, 1.3f, o)
                }
                GestureSymbol.HugHeart -> {
                    translate(12f, 13f) {
                        scale(8.5f, 8.5f, Offset.Zero) { drawPath(UNIT_HEART, ROSE) }
                    }
                    line("M3 9 Q2 17 9 19.5", SKIN, 3f)
                    line("M21 9 Q22 17 15 19.5", SKIN, 3f)
                }
            }
        }
    }
}

/** Offene Hand: Handfläche, vier Finger, Daumen. */
private fun DrawScope.drawHand() {
    drawRoundRect(SKIN, Offset(6.5f, 10f), Size(11f, 11f), CornerRadius(4f))
    for ((x, top) in FINGERS) {
        drawRoundRect(SKIN, Offset(x, top), Size(2.6f, 12f - top), CornerRadius(1.3f))
    }
    rotate(-35f, Offset(6.5f, 15f)) {
        drawRoundRect(SKIN, Offset(3f, 13.5f), Size(6f, 2.8f), CornerRadius(1.4f))
    }
}

/** Pfote mit Ballen und vier Zehen, etwas nach links unten gerückt für die Wellenlinien. */
private fun DrawScope.drawPaw() {
    translate(-1.5f, 2f) {
        scale(0.86f, 0.86f, Offset(10f, 13f)) {
            drawOval(PAW, Offset(11f - 5.2f, 16.5f - 4.2f), Size(10.4f, 8.4f))
            for ((x, y, r) in TOES) drawCircle(PAW, r, Offset(x, y))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Freudensymbole, die bei einer Geste über dem Tierbaby aufsteigen
// ---------------------------------------------------------------------------------------------

enum class JoySymbol { Heart, Star, Note, Sparkle }

/**
 * Zeichnet aufsteigende Freudensymbole. [progress] 0…1 = Verlauf der Freude.
 * Koordinaten relativ zur Fläche, damit es in jeder Kartengröße passt.
 */
fun DrawScope.drawJoySymbols(symbols: List<JoySymbol>, progress: Float) {
    if (progress <= 0f || progress >= 1f || symbols.isEmpty()) return
    val unit = size.minDimension
    JOY_SLOTS.forEachIndexed { i, (startX, delay) ->
        val t = ((progress - delay) / (1f - delay)).coerceIn(0f, 1f)
        if (t <= 0f) return@forEachIndexed
        val x = size.width * startX + sin(t * 9f + i) * unit * 0.03f
        val y = size.height * (0.62f - 0.55f * t)
        val alpha = if (t < 0.75f) 1f else (1f - t) / 0.25f
        val k = unit * (0.045f + 0.035f * sin(t * 3.1f).coerceAtLeast(0f))
        val symbol = symbols[i % symbols.size]
        translate(x, y) { scale(k, k, Offset.Zero) { drawJoySymbol(symbol, alpha) } }
    }
}

private fun DrawScope.drawJoySymbol(symbol: JoySymbol, alpha: Float) {
    when (symbol) {
        JoySymbol.Heart -> drawPath(UNIT_HEART, ROSE, alpha)
        JoySymbol.Star -> drawPath(UNIT_STAR, GOLD, alpha)
        JoySymbol.Sparkle -> drawPath(UNIT_SPARKLE, GOLD, alpha)
        JoySymbol.Note -> {
            drawCircle(VIOLET, 0.42f, Offset(-0.3f, 0.6f), alpha)
            drawRect(VIOLET, Offset(0.05f, -0.9f), Size(0.16f, 1.5f), alpha)
            drawPath(UNIT_FLAG, VIOLET, alpha)
        }
    }
}

// ---------------------------------------------------------------------------------------------

private val ROSE = Color(0xFFFF5D8F)
private val VIOLET = Color(0xFF7A6CF0)
private val GOLD = Color(0xFFFFC93C)
private val SKIN = Color(0xFFF7B68B)
private val COOKIE = Color(0xFFE8A65D)
private val CHIP = Color(0xFF7A4A2A)
private val PAW = Color(0xFFB98A6C)
private val TOES = listOf(
    Triple(5.3f, 11f, 2.1f),
    Triple(8.6f, 7.4f, 2.2f),
    Triple(13.4f, 7.4f, 2.2f),
    Triple(16.7f, 11f, 2.1f),
)

private const val SPEECH_BUBBLE =
    "M5 3 H19 Q22 3 22 6 V13 Q22 16 19 16 H11 L6.5 20.5 V16 H5 Q2 16 2 13 V6 Q2 3 5 3Z"
private const val SCRATCH_LINES = "M15.5 4 q1.25 -1.5 2.5 0 t2.5 0 M15.5 8 q1.25 -1.5 2.5 0 t2.5 0"

private val FINGERS = listOf(6.8f to 5f, 9.8f to 3f, 12.8f to 3f, 15.8f to 5f)
private val CHIPS = listOf(Offset(8f, 9f), Offset(13f, 13f), Offset(8.5f, 16f), Offset(15f, 18f))

/** (Startposition x als Anteil der Breite, Verzögerung 0…1) */
private val JOY_SLOTS = listOf(
    0.22f to 0f, 0.78f to 0.05f, 0.5f to 0.12f, 0.33f to 0.22f,
    0.68f to 0.3f, 0.15f to 0.38f, 0.85f to 0.44f,
)

private val paths = ConcurrentHashMap<String, Path>()
private fun path(d: String): Path = paths.getOrPut(d) { PathParser().parsePathString(d).toPath() }

private fun DrawScope.fill(d: String, color: Color) = drawPath(path(d), color)

private fun DrawScope.line(d: String, color: Color, width: Float) =
    drawPath(
        path(d),
        color,
        style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

/** Symbole in Einheitsgröße (Radius etwa 1), beim Zeichnen skaliert. */
private val UNIT_HEART = Path().apply {
    moveTo(0f, 0.85f)
    cubicTo(-1.25f, 0f, -1.1f, -1f, -0.5f, -1f)
    cubicTo(-0.2f, -1f, 0f, -0.75f, 0f, -0.55f)
    cubicTo(0f, -0.75f, 0.2f, -1f, 0.5f, -1f)
    cubicTo(1.1f, -1f, 1.25f, 0f, 0f, 0.85f)
    close()
}
private val UNIT_STAR = Path().apply {
    for (i in 0 until 10) {
        val r = if (i % 2 == 1) 0.45f else 1f
        val a = i * PI / 5 - PI / 2
        val x = (cos(a) * r).toFloat()
        val y = (sin(a) * r).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
private val UNIT_SPARKLE = Path().apply {
    moveTo(0f, -1f)
    quadraticTo(0.2f, -0.2f, 1f, 0f)
    quadraticTo(0.2f, 0.2f, 0f, 1f)
    quadraticTo(-0.2f, 0.2f, -1f, 0f)
    quadraticTo(-0.2f, -0.2f, 0f, -1f)
    close()
}
private val UNIT_FLAG = Path().apply {
    moveTo(0.21f, -0.9f)
    quadraticTo(0.8f, -0.6f, 0.7f, 0f)
    quadraticTo(0.6f, -0.45f, 0.21f, -0.5f)
    close()
}
