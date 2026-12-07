package de.tierbaby.app.ui.deck

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.tierbaby.app.R
import de.tierbaby.app.ui.components.AnimalCanvas
import de.tierbaby.app.ui.components.GestureIcon
import de.tierbaby.app.ui.components.drawJoySymbols

@Immutable
internal data class DeckPalette(
    val background: Color,
    val ink: Color,
    val soft: Color,
    val card: Color,
    val accent: Color,
)

private val LIGHT_PALETTE = DeckPalette(
    background = Color(0xFFFFEEF3),
    ink = Color(0xFF4A2C3A),
    soft = Color(0xFF9A7484),
    card = Color.White,
    accent = Color(0xFFFF5D8F),
)

private val DARK_PALETTE = DeckPalette(
    background = Color(0xFF2A1B2E),
    ink = Color(0xFFFBE8F0),
    soft = Color(0xFFC9A9BA),
    card = Color(0xFF3B2843),
    accent = Color(0xFFFF5D8F),
)

private val NEXT_COLOR = Color(0xFF7A6CF0)
private val SHADOW_COLOR = Color(0x55AA466E)
private val GESTURE_BUTTON_COLOR = Color(0xF2FFFFFF)

@Composable
internal fun deckPalette(): DeckPalette = if (isSystemInDarkTheme()) DARK_PALETTE else LIGHT_PALETTE

/**
 * Wischen und Antippen einer Karte. Steht vor `graphicsLayer`, damit die Koordinaten
 * unverschoben bleiben und die Geschwindigkeit sauber gemessen wird.
 */
internal fun Modifier.swipeable(
    state: SwipeCardState,
    onTap: (Offset) -> Unit,
    onFling: (right: Boolean) -> Unit,
    onSettle: () -> Unit,
): Modifier = this
    .pointerInput(state) { detectTapGestures(onTap = onTap) }
    .pointerInput(state) {
        val tracker = VelocityTracker()
        val fastVelocity = 1000.dp.toPx()
        val minFastDistance = 30.dp.toPx()
        detectDragGestures(
            onDragStart = { tracker.resetTracking() },
            onDrag = { change, amount ->
                if (!state.isFlying) {
                    change.consume()
                    tracker.addPosition(change.uptimeMillis, change.position)
                    state.drag(amount.x, amount.y)
                }
            },
            onDragEnd = {
                val velocity = tracker.calculateVelocity().x
                if (state.shouldFling(velocity, fastVelocity, minFastDistance)) {
                    onFling(state.flingDirection > 0f)
                } else {
                    onSettle()
                }
            },
            onDragCancel = onSettle,
        )
    }
    .graphicsLayer {
        translationX = state.offsetX
        translationY = state.offsetY * 0.35f + state.hop
        rotationZ = state.offsetX / 16.dp.toPx()
    }

@Composable
internal fun AnimalCard(
    card: CardUiState,
    palette: DeckPalette,
    animate: Boolean,
    modifier: Modifier = Modifier,
    /** Zugrichtung und -stärke (−1 … 1); wird nur beim Zeichnen gelesen. */
    swipeProgress: (() -> Float)? = null,
    joy: JoyState? = null,
    /** null = keine Gesten anbieten (z. B. für die Karte darunter). */
    onGesture: ((Gesture) -> Unit)? = null,
) {
    val showGestures = onGesture != null && card.gestures.isNotEmpty()
    val shape = RoundedCornerShape(34.dp)
    val description = buildString {
        val name = card.nickname ?: card.animal.name
        append(stringResource(R.string.card_description, name, card.line))
        if (card.isCute) append(' ').append(stringResource(R.string.card_status_cute))
        if (card.hasHeart) append(' ').append(stringResource(R.string.card_status_heart))
    }
    Column(
        modifier
            .shadow(18.dp, shape, ambientColor = SHADOW_COLOR, spotColor = SHADOW_COLOR)
            .clip(shape)
            .background(palette.card)
            .semantics { contentDescription = description },
    ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(card.animal.bg),
            contentAlignment = if (showGestures) Alignment.TopCenter else Alignment.Center,
        ) {
            AnimalCanvas(
                animal = card.animal,
                animate = animate,
                hasHeart = card.hasHeart,
                joy = { joy?.laugh ?: 0f },
                modifier = Modifier
                    .padding(top = if (showGestures) 6.dp else 0.dp)
                    .fillMaxWidth(if (showGestures) 0.74f else 0.88f)
                    .aspectRatio(300f / 310f),
            )
            if (joy != null) {
                Canvas(Modifier.matchParentSize()) { drawJoySymbols(joy.symbols, joy.progress) }
            }
            if (showGestures && onGesture != null) {
                GestureBar(
                    gestures = card.gestures,
                    onGesture = onGesture,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp),
                )
            }
            if (swipeProgress != null) {
                SwipeBadge(
                    text = stringResource(R.string.badge_next),
                    color = NEXT_COLOR,
                    angle = -12f,
                    alpha = { (-swipeProgress()).coerceAtLeast(0f) },
                    modifier = Modifier.align(Alignment.TopStart),
                )
                SwipeBadge(
                    text = stringResource(R.string.badge_cute),
                    color = palette.accent,
                    angle = 12f,
                    alpha = { swipeProgress().coerceAtLeast(0f) },
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
        }
        CardText(card, palette)
    }
}

/** Nur Symbole, keine Beschriftung; die Beschreibung ist für Screenreader. */
@Composable
private fun GestureBar(
    gestures: List<Gesture>,
    onGesture: (Gesture) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (gesture in gestures) {
            val description = stringResource(gesture.description)
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(GESTURE_BUTTON_COLOR)
                    .clickable(onClickLabel = description) { onGesture(gesture) }
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                GestureIcon(gesture.symbol, GESTURE_BUTTON_COLOR, Modifier.size(28.dp))
            }
        }
    }
}

@Composable
private fun CardText(card: CardUiState, palette: DeckPalette) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = card.nickname ?: card.animal.name,
            color = palette.ink,
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        if (card.nickname != null) {
            Text(
                text = stringResource(R.string.card_nickname_subtitle, card.animal.name),
                color = palette.soft,
                fontSize = 13.sp,
                maxLines = 1,
            )
        }
        Text(
            text = card.line,
            modifier = Modifier.padding(top = 4.dp),
            color = palette.soft,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            minLines = 2,
            maxLines = 3,
        )
        if (card.isCute) {
            Text(
                text = stringResource(R.string.card_greets_daily),
                modifier = Modifier.padding(top = 2.dp),
                color = palette.accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SwipeBadge(
    text: String,
    color: Color,
    angle: Float,
    alpha: () -> Float,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Text(
        text = text,
        color = color,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .padding(16.dp)
            .graphicsLayer { this.alpha = alpha() }
            .rotate(angle)
            .background(Color.White.copy(alpha = 0.75f), shape)
            .border(3.dp, color, shape)
            .padding(horizontal = 14.dp, vertical = 4.dp),
    )
}

@Composable
internal fun RoundButton(
    size: Dp,
    color: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    Box(
        modifier
            .size(size)
            .shadow(10.dp, CircleShape)
            .clip(CircleShape)
            .background(color)
            .clickable(onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { icon() }
}

@Composable
internal fun Chevron(color: Color, left: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.size(28.dp)) {
        val w = size.width
        val stroke = Stroke(width = w * 0.125f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val tipX = if (left) 0.34f else 0.66f
        val endX = if (left) 0.62f else 0.38f
        val path = Path().apply {
            moveTo(w * endX, w * 0.2f)
            lineTo(w * tipX, w * 0.5f)
            lineTo(w * endX, w * 0.8f)
        }
        drawPath(path, color, style = stroke)
    }
}

@Composable
internal fun HeartIcon(modifier: Modifier = Modifier) {
    Canvas(modifier.size(30.dp)) {
        val s = size.width / 24f
        val path = Path().apply {
            moveTo(12f * s, 21f * s)
            cubicTo(12f * s, 21f * s, 4.5f * s, 16.4f * s, 2.4f * s, 11.8f * s)
            cubicTo(0.9f * s, 8.4f * s, 3f * s, 4.5f * s, 6.7f * s, 4.5f * s)
            cubicTo(8.8f * s, 4.5f * s, 10.3f * s, 5.7f * s, 12f * s, 7.5f * s)
            cubicTo(13.7f * s, 5.7f * s, 15.2f * s, 4.5f * s, 17.3f * s, 4.5f * s)
            cubicTo(21f * s, 4.5f * s, 23.1f * s, 8.4f * s, 21.6f * s, 11.8f * s)
            cubicTo(19.5f * s, 16.4f * s, 12f * s, 21f * s, 12f * s, 21f * s)
            close()
        }
        drawPath(path, Color.White)
    }
}

/**
 * Menü oben rechts mit „Alles zurücksetzen“. Weil sich das nicht rückgängig machen lässt,
 * kommt vorher eine Sicherheitsabfrage. Menü, Zurücksetzen, Bestätigen = 3 Klicks.
 */
@Composable
internal fun ResetMenu(
    palette: DeckPalette,
    onResetConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var confirmOpen by rememberSaveable { mutableStateOf(false) }

    Box(modifier) {
        IconButton(onClick = { menuOpen = true }) {
            MoreIcon(palette.soft, stringResource(R.string.menu_more))
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_reset)) },
                onClick = {
                    menuOpen = false
                    confirmOpen = true
                },
            )
        }
    }

    if (confirmOpen) {
        AlertDialog(
            onDismissRequest = { confirmOpen = false },
            title = { Text(stringResource(R.string.reset_title)) },
            text = { Text(stringResource(R.string.reset_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmOpen = false
                        onResetConfirmed()
                    },
                ) { Text(stringResource(R.string.reset_confirm), color = palette.accent) }
            },
            dismissButton = {
                TextButton(onClick = { confirmOpen = false }) {
                    Text(stringResource(R.string.reset_cancel), color = palette.ink)
                }
            },
            containerColor = palette.card,
            titleContentColor = palette.ink,
            textContentColor = palette.soft,
        )
    }
}

/** Drei Punkte; Beschreibung für Screenreader am Symbol selbst. */
@Composable
private fun MoreIcon(color: Color, description: String) {
    Canvas(
        Modifier
            .size(24.dp)
            .semantics { contentDescription = description },
    ) {
        val r = size.width / 10f
        for (i in 0..2) {
            drawCircle(color, r, Offset(size.width / 2f, size.height * (0.2f + 0.3f * i)))
        }
    }
}
