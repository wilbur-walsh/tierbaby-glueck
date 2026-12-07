package de.tierbaby.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import de.tierbaby.app.data.model.Animal
import de.tierbaby.app.data.model.Ear
import de.tierbaby.app.data.model.Nose
import de.tierbaby.app.data.model.PINK
import de.tierbaby.app.data.model.Part
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zeichnet ein Tierbaby. Atmen und Blinzeln laufen nur in der Zeichenphase
 * (kein Recompose pro Frame) und stoppen automatisch, wenn die App im Hintergrund ist.
 */
@Composable
fun AnimalCanvas(
    animal: Animal,
    animate: Boolean,
    hasHeart: Boolean,
    modifier: Modifier = Modifier,
    /** Freude 0…1 (lachendes Gesicht); wird nur beim Zeichnen gelesen. */
    joy: () -> Float = { 0f },
) {
    if (!animate) {
        Canvas(modifier) { drawAnimal(animal, 0f, 1f, if (hasHeart) 0.25f else null, joy()) }
        return
    }
    val t = rememberInfiniteTransition(label = "pet")
    val breathe = t.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(BREATHE_MS, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathe",
    )
    val delay = remember(animal.id) { Random.nextInt(0, 4000) }
    val blink = t.animateFloat(
        initialValue = 1f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4600
                1f at 4280
                0.1f at 4395
                1f at 4510
            },
            initialStartOffset = StartOffset(delay),
        ),
        label = "blink",
    )
    // Funkeln läuft nur bei Tierchen mit Herz
    val sparkle = if (hasHeart) {
        t.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(SPARKLE_MS, easing = LinearEasing)),
            label = "sparkle",
        )
    } else {
        null
    }
    Canvas(modifier) { drawAnimal(animal, breathe.value, blink.value, sparkle?.value, joy()) }
}

private const val BREATHE_MS = 1600
private const val SPARKLE_MS = 1800

// ---------------------------------------------------------------------------------------------
// Zeichenwerkzeuge – Koordinaten im Raster 300 × 310, wie in der Web-Version
// ---------------------------------------------------------------------------------------------

private val INK = Color(0xFF3A2430)
private val WHITE = Color.White
private val ORANGE = Color(0xFFFF9F3A)
// Thread-sicher: Benachrichtigungsbilder werden im Hintergrund gezeichnet
private val paths = ConcurrentHashMap<String, Path>()

private fun path(d: String): Path = paths.getOrPut(d) { PathParser().parsePathString(d).toPath() }

private fun DrawScope.ell(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    color: Color,
    rot: Float = 0f,
    alpha: Float = 1f,
) {
    val tl = Offset(cx - rx, cy - ry)
    val sz = Size(rx * 2, ry * 2)
    if (rot == 0f) {
        drawOval(color, tl, sz, alpha)
    } else {
        rotate(rot, Offset(cx, cy)) { drawOval(color, tl, sz, alpha) }
    }
}

private fun DrawScope.circ(cx: Float, cy: Float, r: Float, color: Color, alpha: Float = 1f) =
    drawCircle(color, r, Offset(cx, cy), alpha)

private fun DrawScope.fill(d: String, color: Color, alpha: Float = 1f) =
    drawPath(path(d), color, alpha)

private fun DrawScope.line(d: String, color: Color, width: Float, alpha: Float = 1f) =
    drawPath(path(d), color, alpha, Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

/** Zeichnet etwas links und gespiegelt rechts. */
private inline fun DrawScope.mir(block: DrawScope.() -> Unit) {
    block()
    scale(-1f, 1f, Offset(150f, 0f)) { block() }
}

private val SPIKES: Path by lazy {
    Path().apply {
        for (i in 0 until 40) {
            val a = i / 40.0 * PI * 2
            val r = if (i % 2 == 1) 92.0 else 120.0
            val x = (150 + cos(a) * r * 1.05).toFloat()
            val y = (150 + sin(a) * r * 0.95).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

private const val SPARKLE = "M0 -10 Q2 -2 10 0 Q2 2 0 10 Q-2 2 -10 0 Q-2 -2 0 -10Z"
private const val NOSE = "M140 174 Q150 168 160 174 Q157 183 150 184 Q143 183 140 174Z"
private const val FOX_CHEEKS =
    "M60 160 Q100 150 150 196 Q200 150 240 160 Q220 226 150 228 Q80 226 60 160Z"
private const val KITTEN_STRIPES = "M136 72 Q140 88 134 100 M150 68 V98 M164 72 Q160 88 166 100"
private const val PENGUIN_FACE =
    "M68 150 Q66 96 150 114 Q234 96 232 150 Q228 222 150 224 Q72 222 68 150Z"
private const val RACCOON_MASK = "M150 158 Q124 126 84 138 Q74 168 102 176 Q132 174 150 166Z"
private val GILLS = listOf(
    Triple(70f, 104f, -50f),
    Triple(54f, 138f, -80f),
    Triple(64f, 174f, -112f),
)

private fun DrawScope.mouth(y: Float) =
    line("M138 $y Q144 ${y + 8} 150 $y Q156 ${y + 8} 162 $y", INK, 3.2f)

private fun DrawScope.mouthOrLaugh(y: Float, laughing: Boolean) =
    if (laughing) laugh(y) else mouth(y)

/** Weit offenes, fröhliches Lachen mit Zünglein. */
private fun DrawScope.laugh(y: Float) {
    fill("M136 $y Q150 ${y + 24} 164 $y Z", INK)
    ell(150f, y + 8f, 6.5f, 3.5f, TONGUE)
}

private val TONGUE = Color(0xFFFF7A9C)
private const val LAUGH_THRESHOLD = 0.05f

// ---------------------------------------------------------------------------------------------

/**
 * Zeichnet [a] in die aktuelle Fläche (Raster 300 × 310).
 * [sparkle] = Funkel-Phase 0…1 für Tierchen mit Herz, null = kein Funkeln.
 * [joy] = Freude 0…1: lachende Augen, offenes Lachen, rote Bäckchen.
 */
fun DrawScope.drawAnimal(
    a: Animal,
    breathe: Float,
    blink: Float,
    sparkle: Float? = null,
    joy: Float = 0f,
) {
    val s = size.width / 300f
    scale(s, s, Offset.Zero) {
        drawBack(a)
        val sx = 1f + 0.025f * breathe
        val sy = 1f - 0.015f * breathe
        scale(sx, sy, Offset(150f, 295f)) { drawPet(a, blink, sparkle, joy) }
        translate(250f, 60f) { scale(1.1f, 1.1f, Offset.Zero) { fill(SPARKLE, WHITE, 0.9f) } }
        translate(40f, 110f) { scale(0.7f, 0.7f, Offset.Zero) { fill(SPARKLE, WHITE, 0.8f) } }
        if (sparkle != null) drawAura(sparkle)
    }
}

/** Glitzer rund um den Kopf, versetzt pulsierend. */
private fun DrawScope.drawAura(phase: Float) {
    AURA.forEachIndexed { i, (x, y, color) ->
        val p = twinkle(phase + i * 0.21f)
        translate(x, y) {
            rotate(p * 45f, Offset.Zero) {
                val k = 0.45f + 0.55f * p
                scale(k, k, Offset.Zero) { fill(SPARKLE, color, 0.35f + 0.65f * p) }
            }
        }
    }
}

/** 0…1…0 innerhalb einer Phase. */
private fun twinkle(phase: Float): Float = abs(sin((phase % 1f) * PI)).toFloat()

private val GOLD = Color(0xFFFFE07A)
private val ROSE = Color(0xFFFF9EC7)
private val EYE_SHINE = Color(0xFF9B5C8F)
private val AURA = listOf(
    Triple(52f, 70f, GOLD),
    Triple(258f, 128f, ROSE),
    Triple(218f, 26f, GOLD),
    Triple(84f, 236f, ROSE),
    Triple(232f, 214f, WHITE),
)

/** Alles hinter dem Kopf: Ohren, Mähne, Stacheln, Kiemen. */
private fun DrawScope.drawBack(a: Animal) {
    val c = a.fur
    if (a.has(Part.Spikes)) {
        drawPath(SPIKES, a.accent)
        drawPath(SPIKES, a.accent, style = Stroke(width = 8f, join = StrokeJoin.Round))
    }
    if (a.has(Part.Mane)) for (i in 0 until 16) {
        val g = i / 16.0 * PI * 2
        circ((150 + cos(g) * 98).toFloat(), (150 + sin(g) * 86).toFloat(), 30f, a.accent)
    }
    if (a.has(Part.Gills)) mir {
        for ((x, y, r) in GILLS) {
            ell(x, y, 11f, 30f, Color(0xFFFF86AD), r)
            ell(x, y, 4f, 20f, Color(0xFFFFB0C9), r)
        }
    }
    if (a.has(Part.ElephantEars)) mir {
        ell(62f, 150f, 56f, 68f, c, -10f)
        ell(66f, 150f, 38f, 50f, Color(0xFFF6C8D4), -10f)
    }
    if (a.has(Part.Cow)) mir { ell(106f, 66f, 9f, 16f, Color(0xFFF7E3B5), -20f) }

    when (a.ear) {
        Ear.Deer -> mir {
            ell(70f, 92f, 22f, 44f, c, -52f)
            ell(72f, 92f, 11f, 30f, a.inner, -52f)
        }
        Ear.Cat, Ear.Tuft -> {
            val tuft = a.ear == Ear.Tuft
            val top = if (a.tall) 18 else if (tuft) 62 else 30
            val base = if (tuft) 108 else 104
            val outer = if (tuft) a.inner else c
            mir {
                val d = "M80 $base L76 $top L138 72Z"
                fill(d, outer)
                line(d, outer, 14f)
                if (!tuft) {
                    val i = "M90 92 L86 ${top + 24} L124 76Z"
                    fill(i, a.inner)
                    line(i, a.inner, 6f)
                }
            }
        }
        Ear.Bunny -> mir {
            ell(112f, 48f, 21f, 60f, c, -14f)
            ell(112f, 54f, 10f, 44f, a.inner, -14f)
        }
        Ear.Round -> mir {
            val x = if (a.small) 92f else 84f
            val y = if (a.small) 84f else 78f
            circ(x, y, if (a.small) 20f else 30f, a.earColor ?: c)
            circ(x, y, if (a.small) 10f else 16f, a.inner)
        }
        Ear.Mouse -> mir {
            circ(76f, 80f, 44f, c)
            circ(76f, 80f, 29f, a.inner)
        }
        Ear.Koala -> mir {
            circ(70f, 96f, 44f, c)
            circ(72f, 98f, 28f, a.inner)
        }
        Ear.Lamb -> mir {
            ell(64f, 132f, 34f, 16f, a.accent, -22f)
            ell(66f, 132f, 20f, 8f, PINK, -22f)
        }
        Ear.Flop, null -> Unit // Schlappohren liegen vor dem Kopf
    }
    if (a.has(Part.Tuft)) fill("M146 70 Q132 34 150 46 Q156 26 166 52 Q172 44 168 70Z", a.accent)
}

/** Körper, Kopf und Gesicht – alles, was mitatmet. */
private fun DrawScope.drawPet(a: Animal, blink: Float, sparkle: Float?, joy: Float) {
    val c = a.fur
    val c2 = a.light
    val limb = a.arm ?: c

    // Körper und Füßchen
    ell(150f, 240f, 86f, 58f, c)
    ell(150f, 250f, 52f, 38f, c2)
    mir {
        ell(112f, 290f, 26f, 13f, limb)
        ell(112f, 292f, 10f, 5f, if (a.has(Part.Wings)) a.accent else PINK, alpha = 0.7f)
    }
    when {
        a.has(Part.Wings) -> mir { ell(72f, 236f, 18f, 36f, a.accent, 28f) }
        a.has(Part.Flippers) -> mir { ell(80f, 250f, 16f, 34f, Color(0xFFE3E5EF), 40f) }
        else -> mir { ell(112f, 238f, 17f, 24f, limb, -18f) }
    }
    if (a.has(Part.Fluff)) {
        val xs = floatArrayOf(80f, 104f, 128f, 150f, 172f, 196f, 220f)
        xs.forEachIndexed { i, x -> fluffBall(x, 200f + (i % 2) * 8f, c) }
    }

    // Kopf
    ell(150f, 148f, 94f, 82f, c)
    if (a.ear == Ear.Flop) mir { ell(66f, 140f, 27f, 54f, a.accent, 16f) }
    if (a.has(Part.Fluff)) {
        val xs = floatArrayOf(106f, 128f, 150f, 172f, 194f)
        xs.forEachIndexed { i, x -> fluffBall(x, 76f + if (i % 2 == 1) -8f else 0f, c) }
    }
    if (a.has(Part.Fox)) fill(FOX_CHEEKS, c2)
    if (a.has(Part.Stripes)) line(KITTEN_STRIPES, a.accent, 7f)
    if (a.has(Part.Spot)) ell(186f, 146f, 30f, 27f, a.accent, alpha = 0.55f)
    if (a.has(Part.Face)) fill(PENGUIN_FACE, c2)
    if (a.has(Part.Sloth)) {
        ell(150f, 162f, 76f, 56f, c2)
        mir { ell(112f, 154f, 32f, 15f, Color(0xFF6B4A36), -14f) }
    }
    if (a.has(Part.Cow)) {
        ell(202f, 104f, 28f, 20f, Color(0xFF5A4A52), 20f)
        ell(88f, 122f, 14f, 11f, Color(0xFF5A4A52))
    }
    if (a.has(Part.Dots)) mir {
        circ(118f, 96f, 5f, WHITE, 0.85f)
        circ(104f, 112f, 4f, WHITE, 0.85f)
        circ(134f, 84f, 3.5f, WHITE, 0.85f)
    }
    if (a.has(Part.Raccoon)) mir { fill(RACCOON_MASK, Color(0xFF3D3440)) }
    if (a.has(Part.RedPanda)) mir {
        ell(114f, 120f, 13f, 8f, WHITE)
        line("M106 172 Q104 186 110 196", Color(0xFFB4532F), 6f)
    }
    if (a.has(Part.Cheeks)) mir { ell(96f, 184f, 38f, 30f, c2) }
    if (a.has(Part.Panda)) mir { ell(114f, 152f, 25f, 31f, Color(0xFF2D2630), 28f) }
    if (a.has(Part.Rings)) mir { circ(116f, 150f, 30f, c2) }
    if (a.muzzle) ell(150f, 186f, 34f, 24f, c2)

    // Bäckchen und Kulleraugen
    val laughing = joy > LAUGH_THRESHOLD
    val blushAlpha = 0.55f + 0.35f * joy.coerceIn(0f, 1f)
    mir { ell(94f, 182f, 16f, 9f, Color(0xFFFF8FAB), alpha = blushAlpha) }
    for (x in floatArrayOf(116f, 184f)) {
        if (laughing) {
            // Lachende Augen: zugekniffen zu kleinen Bögen
            line("M${x - 12f} 157 Q$x 137 ${x + 12f} 157", INK, 5.5f)
            continue
        }
        scale(1f, blink, Offset(x, 152f)) {
            circ(x, 152f, 17f, INK)
            if (sparkle == null) {
                circ(x - 6f, 145f, 7f, WHITE)
                circ(x + 6f, 159f, 3f, WHITE)
            } else {
                drawSparklingEye(x, sparkle)
            }
        }
    }

    // Näschen und Mündchen
    when (a.nose) {
        Nose.Dark, Nose.Pink -> {
            fill(NOSE, if (a.nose == Nose.Pink) Color(0xFFFF86A6) else INK)
            line("M150 184 V189", INK, 3f)
            mouthOrLaugh(189f, laughing)
        }
        Nose.Koala -> {
            ell(150f, 176f, 16f, 22f, Color(0xFF4A3D4C))
            ell(145f, 168f, 5f, 7f, WHITE, alpha = 0.35f)
            mouthOrLaugh(204f, laughing)
        }
        Nose.Beak -> fill("M136 174 Q150 164 164 174 Q150 192 136 174Z", ORANGE)
        Nose.Bill -> {
            ell(150f, 182f, 28f, 13f, ORANGE)
            line("M128 182 Q150 190 172 182", Color(0xFFE8822A), 2.5f)
        }
        Nose.Snout -> {
            ell(150f, 182f, 26f, 18f, Color(0xFFFF9FB5))
            ell(141f, 182f, 4.5f, 6.5f, Color(0xFFD0607F))
            ell(159f, 182f, 4.5f, 6.5f, Color(0xFFD0607F))
            mouthOrLaugh(206f, laughing)
        }
        Nose.Smile -> if (laughing) laugh(186f) else line("M120 186 Q150 210 180 186", INK, 3.6f)
        Nose.None -> Unit
    }
    if (a.has(Part.Trunk)) {
        val d = "M136 170 Q132 212 146 232 Q160 246 172 232 Q176 224 168 222 Q156 220 160 170Z"
        fill(d, c)
        line(d, Color(0xFFA7AEC8), 2f)
        line("M140 196 H158 M142 212 H160", Color(0xFFA7AEC8), 2f)
    }
    if (a.has(Part.Teeth)) {
        drawRoundRect(WHITE, Offset(143f, 193f), Size(14f, 10f), CornerRadius(3f, 3f))
        drawRoundRect(
            INK, Offset(143f, 193f), Size(14f, 10f), CornerRadius(3f, 3f), style = Stroke(2f),
        )
        line("M150 193 V203", INK, 1.5f)
    }
    if (a.has(Part.Whiskers)) mir {
        circ(130f, 190f, 2.2f, INK, 0.5f)
        circ(124f, 182f, 2.2f, INK, 0.5f)
        line("M108 186 L72 180 M108 194 L74 198", INK, 2f, 0.35f)
    }
}

/** Funkelaugen: glänzender Schimmer unten, großer Lichtpunkt und ein pulsierendes Sternchen. */
private fun DrawScope.drawSparklingEye(x: Float, phase: Float) {
    val p = twinkle(phase)
    ell(x, 160f, 12f, 7f, EYE_SHINE, alpha = 0.8f)
    circ(x - 6f, 144f, 8f, WHITE)
    circ(x - 1f, 161f, 2.6f, WHITE, 0.9f)
    translate(x + 6f, 150f) {
        rotate(p * 90f, Offset.Zero) {
            scale(0.3f + 0.35f * p, 0.3f + 0.35f * p, Offset.Zero) { fill(SPARKLE, WHITE) }
        }
    }
}

private fun DrawScope.fluffBall(x: Float, y: Float, c: Color) {
    circ(x, y, 22f, c)
    drawCircle(Color(0xFFF1E6D6), 22f, Offset(x, y), style = Stroke(2f))
}
