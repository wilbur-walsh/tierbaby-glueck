package de.tierbaby.app.ui.deck

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.tierbaby.app.R
import de.tierbaby.app.ui.components.AnimalCanvas
import de.tierbaby.app.ui.components.GestureIcon
import de.tierbaby.app.ui.components.ShareIcon
import de.tierbaby.app.ui.components.drawJoySymbols
import de.tierbaby.app.ui.licenses.OpenSourceLicensesDialog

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
private const val LETTER_TINT = 0.12f

/** Bäckchen des Süß-Symbols, in hell und dunkel gut sichtbar. */
private val CHEEK_COLOR = Color(0xFFFF8A9B)

/**
 * Tippfläche des Teilen-Symbols: 48 dp, die empfohlene Mindestgröße für Barrierefreiheit.
 * Zugleich der freie Rand links und rechts der Überschrift, damit sie mittig bleibt.
 */
private val SHARE_BUTTON_SIZE = 48.dp

/** Text auf der Karte: Zeilenhöhe in sp, wächst also mit der Schriftgröße mit. */
private val CARD_TEXT_LINE_HEIGHT = 20.sp

/** Aufgeklappt höchstens so viele Zeilen hoch, damit das Tierbaby sichtbar bleibt. */
private const val EXPANDED_TEXT_MAX_LINES = 9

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
    /** Teilen des Briefchens; null = kein Teilen-Symbol (z. B. für die Karte darunter). */
    onShareLetter: (() -> Unit)? = null,
) {
    val showGestures = onGesture != null && card.gestures.isNotEmpty()
    val shape = RoundedCornerShape(34.dp)
    val description = buildString {
        val name = card.nickname ?: card.animal.name
        append(stringResource(R.string.card_description, name, card.letter ?: card.line))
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
            if (showGestures) {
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
        // Ausklappen nur auf der obersten Karte; die Karte darunter ist nicht bedienbar.
        CardText(card, palette, expandable = onGesture != null, onShareLetter = onShareLetter)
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
private fun CardText(
    card: CardUiState,
    palette: DeckPalette,
    expandable: Boolean,
    onShareLetter: (() -> Unit)?,
) {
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
        if (card.letter != null) {
            LetterBubble(card.letter, palette, expandable, onShareLetter)
        } else {
            ExpandableText(
                text = card.line,
                color = palette.soft,
                toggleColor = palette.accent,
                collapsedLines = 3,
                expandable = expandable,
                modifier = Modifier.padding(top = 4.dp),
                minLines = 2,
            )
        }
        // Mit Brief ist klar, dass es schreibt; ohne erinnert der Hinweis daran.
        if (card.isCute && card.letter == null) {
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

/** Die Nachricht aus der angetippten Push-Nachricht, wie ein kleines Briefchen. */
@Composable
private fun LetterBubble(
    letter: String,
    palette: DeckPalette,
    expandable: Boolean,
    onShare: (() -> Unit)?,
) {
    Column(
        Modifier
            .padding(top = 6.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.accent.copy(alpha = LETTER_TINT))
            // Mit Teilen-Symbol oben weniger Rand: Die Tippfläche bringt eigenen Abstand mit
            .padding(
                start = 14.dp,
                end = 14.dp,
                top = if (onShare != null) 0.dp else 8.dp,
                bottom = 8.dp,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Überschrift mittig; das Teilen-Symbol rechts daneben, ohne eigenen Text
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.card_letter_title),
                // Rand nur mit Symbol: hält die Überschrift mittig, ohne sie zu überdecken
                modifier = if (onShare != null) {
                    Modifier.padding(horizontal = SHARE_BUTTON_SIZE)
                } else {
                    Modifier
                },
                color = palette.accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (onShare != null) {
                ShareButton(
                    tint = palette.accent,
                    onClick = onShare,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = 8.dp),
                )
            }
        }
        ExpandableText(
            text = letter,
            color = palette.ink,
            toggleColor = palette.accent,
            collapsedLines = 4,
            expandable = expandable,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

/**
 * Teilen-Symbol des Briefchens. Nur das Symbol ist sichtbar; Screenreader sagen einmal
 * „Gruß teilen, Schaltfläche“. Der Tipp löst weder Konfetti noch Wischen aus.
 */
@Composable
private fun ShareButton(tint: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.action_share_letter)
    Box(
        modifier
            .size(SHARE_BUTTON_SIZE)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        ShareIcon(color = tint, modifier = Modifier.size(20.dp))
    }
}

/**
 * Text, der eingeklappt höchstens [collapsedLines] Zeilen zeigt. Passt er nicht ganz,
 * steht darunter „Weiterlesen ▾“, und ein Tipp auf den Text klappt ihn ganz auf. Zuklappen
 * geht nur über „Einklappen ▴“: So klappt ein Tipp beim Lesen oder Scrollen nichts
 * versehentlich zu. Sehr lange Texte lassen sich aufgeklappt senkrecht scrollen; zur Seite
 * wischen bleibt Wischen. Passt alles hinein, gibt es nichts zu tippen: Ein Tipp auf die
 * Karte bleibt dann Konfetti. Screenreader lesen den ganzen Text vor und hören „Schaltfläche,
 * eingeklappt“ bzw. „aufgeklappt“; die Dreiecke ▾ ▴ werden nicht vorgelesen.
 */
@Composable
private fun ExpandableText(
    text: String,
    color: Color,
    toggleColor: Color,
    collapsedLines: Int,
    expandable: Boolean,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
) {
    // Je Text: kommt ein anderer Text (z. B. ein Briefchen), ist er wieder eingeklappt.
    var expanded by rememberSaveable(text) { mutableStateOf(false) }
    var overflows by remember(text) { mutableStateOf(false) }
    // Außerhalb des if: Die Leseposition bleibt, solange der Text aufgeklappt ist.
    val scroll = rememberScrollState()
    val canToggle = expandable && (overflows || expanded)
    val expandLabel = stringResource(R.string.text_expand_label)
    val collapseLabel = stringResource(R.string.text_collapse_label)
    val collapsedState = stringResource(R.string.text_state_collapsed)
    val expandedState = stringResource(R.string.text_state_expanded)
    // Mit der Schriftgröße skaliert: Bei großer Schrift passen trotzdem ~9 Zeilen.
    val maxHeight = with(LocalDensity.current) {
        (CARD_TEXT_LINE_HEIGHT * EXPANDED_TEXT_MAX_LINES).toDp()
    }
    Column(
        modifier
            .fillMaxWidth()
            .animateContentSize()
            .then(
                if (canToggle && !expanded) {
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClickLabel = expandLabel, role = Role.Button) {
                            expanded = true
                        }
                        .semantics { stateDescription = collapsedState }
                } else {
                    Modifier
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = text,
            modifier = if (expanded) {
                Modifier
                    .heightIn(max = maxHeight)
                    .verticalScroll(scroll)
                    // Tipp beim Lesen: nichts tun, auch kein Konfetti auf der Karte.
                    .pointerInput(Unit) { detectTapGestures { } }
            } else {
                Modifier
            },
            color = color,
            fontSize = 15.sp,
            lineHeight = CARD_TEXT_LINE_HEIGHT,
            textAlign = TextAlign.Center,
            minLines = minLines,
            maxLines = if (expanded) Int.MAX_VALUE else collapsedLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
        )
        if (canToggle) {
            Text(
                text = stringResource(
                    if (expanded) R.string.text_collapse else R.string.text_expand,
                ),
                modifier = Modifier
                    .then(
                        if (expanded) {
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClickLabel = collapseLabel, role = Role.Button) {
                                    expanded = false
                                }
                                .semantics {
                                    contentDescription = collapseLabel
                                    stateDescription = expandedState
                                }
                        } else {
                            // Eingeklappt spricht der Schalter oben (ganzer Text); ohne ▾.
                            Modifier.semantics { contentDescription = expandLabel }
                        },
                    )
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                color = toggleColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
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

/**
 * Symbol des Süß-Knopfs: ein strahlendes Gesicht mit fröhlich zugekniffenen Augen und
 * roten Bäckchen. Eindeutig „süß“, kein Pfeil, der wie „weiter“ aussieht.
 */
@Composable
internal fun CuteIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(30.dp)) {
        val s = size.width / 24f
        val stroke = Stroke(width = 1.9f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(color, radius = 10f * s, center = Offset(12f * s, 12f * s), style = stroke)
        // Fröhlich zugekniffene Augen: ^ ^
        for (x in listOf(8.4f, 15.6f)) {
            val eye = Path().apply {
                moveTo((x - 2f) * s, 10.6f * s)
                quadraticTo(x * s, 7.6f * s, (x + 2f) * s, 10.6f * s)
            }
            drawPath(eye, color, style = stroke)
        }
        // Breites Lächeln
        val smile = Path().apply {
            moveTo(7.6f * s, 14f * s)
            quadraticTo(12f * s, 19.2f * s, 16.4f * s, 14f * s)
        }
        drawPath(smile, color, style = stroke)
        // Rote Bäckchen
        for (x in listOf(5.9f, 18.1f)) {
            drawCircle(CHEEK_COLOR, radius = 1.6f * s, center = Offset(x * s, 13.6f * s))
        }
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
 * Menü oben rechts mit „Alles zurücksetzen“ und „Open-Source-Lizenzen“. Weil sich das
 * Zurücksetzen nicht rückgängig machen lässt, kommt vorher eine Sicherheitsabfrage.
 * Menü, Zurücksetzen, Bestätigen = 3 Klicks.
 */
@Composable
internal fun ResetMenu(
    palette: DeckPalette,
    onResetConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var confirmOpen by rememberSaveable { mutableStateOf(false) }
    var licensesOpen by rememberSaveable { mutableStateOf(false) }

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
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_licenses)) },
                onClick = {
                    menuOpen = false
                    licensesOpen = true
                },
            )
        }
    }

    if (licensesOpen) {
        OpenSourceLicensesDialog(
            onDismiss = { licensesOpen = false },
            containerColor = palette.background,
            contentColor = palette.ink,
            secondaryColor = palette.soft,
            accentColor = palette.accent,
        )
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
