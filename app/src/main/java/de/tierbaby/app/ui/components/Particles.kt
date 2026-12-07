package de.tierbaby.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private const val RECT = 0
private const val DOT = 1
private const val HEART = 2
private const val STAR = 3
private const val MAX_PARTICLES = 900

private class Particle(
    var x: Float, var y: Float, var vx: Float, var vy: Float,
    var rot: Float, val spin: Float, val size: Float, val color: Color, val kind: Int,
    var wobble: Float, val gravity: Float, val maxFall: Float,
)

private val CONFETTI = listOf(
    0xFFFF5D8F, 0xFFFFB3C4, 0xFFFFD84D, 0xFF7FD6FF, 0xFF9B8CFF, 0xFF7BE0AD, 0xFFFFA96B, 0xFFFFFFFF,
).map { Color(it) }
private val HEARTS = listOf(
    0xFFFF3D7F, 0xFFFF5D8F, 0xFFFF86A6, 0xFFFFB3C4, 0xFFFF4F6D, 0xFFE83A8A, 0xFFFFC2D4, 0xFFFF9EC7,
).map { Color(it) }
private val CONFETTI_KINDS = intArrayOf(RECT, DOT, STAR)

/** Herz und Stern in Einheitsgröße; beim Zeichnen nur skaliert. */
private val UNIT_HEART = Path().apply {
    moveTo(0f, 0.35f)
    cubicTo(-1.1f, -0.3f, -0.4f, -1f, 0f, -0.35f)
    cubicTo(0.4f, -1f, 1.1f, -0.3f, 0f, 0.35f)
    close()
}
private val UNIT_STAR = Path().apply {
    for (i in 0 until 10) {
        val r = if (i % 2 == 1) 0.4f else 1f
        val a = i * PI / 5 - PI / 2
        val x = (cos(a) * r).toFloat()
        val y = (sin(a) * r).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/**
 * Konfetti und Herzchen. Die Animationsschleife läuft nur, solange Teilchen sichtbar sind,
 * danach gibt es keine Frames und keinen Akkuverbrauch mehr.
 */
@Stable
class ParticleSystem {
    private val items = ArrayList<Particle>()
    internal var frame by mutableIntStateOf(0)
    internal var running by mutableStateOf(false)
    private var w = 0f
    private var h = 0f
    private var d = 1f

    fun setBounds(width: Float, height: Float, density: Float) {
        w = width; h = height; d = density
    }

    /** Konfetti: Ausbruch am Finger plus Regen von oben. */
    fun confetti(x: Float, y: Float) {
        repeat(70) {
            val a = -PI / 2 + (Random.nextDouble() - 0.5) * PI * 1.4
            val s = (5 + Random.nextFloat() * 9) * d
            add(
                x = x, y = y, vx = (cos(a) * s).toFloat(), vy = (sin(a) * s).toFloat(),
                color = CONFETTI.random(), kind = CONFETTI_KINDS.random(),
                size = (6 + Random.nextFloat() * 7) * d, g = 0.16f * d, maxFall = 99f * d,
            )
        }
        repeat(150) {
            add(
                x = Random.nextFloat() * w,
                y = -20 * d - Random.nextFloat() * h * 0.6f,
                vx = (Random.nextFloat() - 0.5f) * 2 * d,
                vy = (2 + Random.nextFloat() * 3) * d,
                color = CONFETTI.random(), kind = CONFETTI_KINDS.random(),
                size = (6 + Random.nextFloat() * 7) * d, g = 0.16f * d, maxFall = 99f * d,
            )
        }
        running = true
    }

    /** Herzchenregen: viele Herzen schweben langsam herunter, ein paar steigen vom Knopf auf. */
    fun hearts(x: Float, y: Float) {
        repeat(60) {
            val a = -PI / 2 + (Random.nextDouble() - 0.5) * PI * 0.9
            val s = (6 + Random.nextFloat() * 10) * d
            add(
                x = x, y = y, vx = (cos(a) * s).toFloat(), vy = (sin(a) * s).toFloat(),
                color = HEARTS.random(), kind = HEART,
                size = (10 + Random.nextFloat() * 14) * d, g = 0.05f * d,
                maxFall = (2.2f + Random.nextFloat() * 2) * d,
            )
        }
        repeat(260) {
            val big = Random.nextFloat() < 0.35f
            val baseSize = if (big) 18 else 10
            val extraSize = if (big) 22 else 14
            add(
                x = Random.nextFloat() * w,
                y = -30 * d - Random.nextFloat() * h * 1.4f,
                vx = (Random.nextFloat() - 0.5f) * 1.2f * d,
                vy = (1 + Random.nextFloat() * 2) * d,
                color = HEARTS.random(), kind = HEART,
                size = (baseSize + Random.nextFloat() * extraSize) * d, g = 0.05f * d,
                maxFall = (2.2f + Random.nextFloat() * 2) * d,
            )
        }
        running = true
    }

    /** Verwirft alle Teilchen, z. B. wenn die App in den Hintergrund geht. */
    fun clear() {
        items.clear()
        running = false
        frame++
    }

    private fun add(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        color: Color,
        kind: Int,
        size: Float,
        g: Float,
        maxFall: Float,
    ) {
        if (items.size >= MAX_PARTICLES) items.removeAt(0)
        val spinRange = if (kind == HEART) 0.04f else 0.3f
        val spin = (Random.nextFloat() - 0.5f) * spinRange
        val rot = if (kind == HEART) (Random.nextFloat() - 0.5f) * 0.6f else Random.nextFloat() * 6f
        val wobble = Random.nextFloat() * 6f
        items.add(Particle(x, y, vx, vy, rot, spin, size, color, kind, wobble, g, maxFall))
    }

    /**
     * Ein Physikschritt; [k] = vergangene Zeit in 60-fps-Frames.
     * Gibt false zurück, wenn alle Teilchen weg sind.
     */
    internal fun step(k: Float): Boolean {
        val drag = 0.985.pow(k.toDouble()).toFloat()
        val it = items.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.vy = min(p.vy + p.gravity * k, p.maxFall)
            p.vx *= drag; p.vy *= drag
            p.wobble += 0.08f * k
            p.x += (p.vx + sin(p.wobble) * 0.8f * d) * k
            p.y += p.vy * k
            p.rot += p.spin * k
            if (p.y > h + 30 * d) it.remove()
        }
        frame++
        return items.isNotEmpty()
    }

    internal fun draw(scope: DrawScope) = with(scope) {
        for (p in items) {
            withTransform({
                translate(p.x, p.y)
                rotate(p.rot * 57.29578f, Offset.Zero)
            }) {
                when (p.kind) {
                    RECT -> withTransform({ scale(1f, cos(p.wobble * 2), Offset.Zero) }) {
                        drawRect(
                            p.color,
                            Offset(-p.size / 2, -p.size / 3),
                            Size(p.size, p.size * 0.66f),
                        )
                    }
                    DOT -> drawCircle(p.color, p.size / 2.4f, Offset.Zero)
                    HEART -> drawUnit(UNIT_HEART, p.size * 0.9f, p.color)
                    else -> drawUnit(UNIT_STAR, p.size * 0.7f, p.color)
                }
            }
        }
    }
}

private fun DrawScope.drawUnit(path: Path, factor: Float, color: Color) {
    withTransform({ scale(factor, factor, Offset.Zero) }) { drawPath(path, color) }
}

@Composable
fun ParticleLayer(system: ParticleSystem, modifier: Modifier = Modifier) {
    LaunchedEffect(system.running) {
        if (!system.running) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val k = ((now - last) / 16_666_667f).coerceIn(0.2f, 3f)
            last = now
            if (!system.step(k)) break
        }
        system.running = false
    }
    Canvas(modifier) {
        // Den Zähler zu lesen abonniert ihn: jeder Physikschritt zeichnet neu
        if (system.frame >= 0) system.draw(this)
    }
}
