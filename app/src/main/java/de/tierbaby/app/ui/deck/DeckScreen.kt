package de.tierbaby.app.ui.deck

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.withStarted
import de.tierbaby.app.LaunchRequest
import de.tierbaby.app.R
import de.tierbaby.app.ui.components.ParticleLayer
import de.tierbaby.app.ui.components.ParticleSystem
import de.tierbaby.app.ui.share.GreetingSharing
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Bildschirm-Einstieg: holt das ViewModel und reicht nur Zustand und Aktionen weiter.
 * Fragt nach der Benachrichtigungs-Erlaubnis genau dann, wenn sie gebraucht wird:
 * beim ersten Tierbaby, das als süß bewertet wird.
 */
@Composable
fun DeckRoute(
    modifier: Modifier = Modifier,
    launchRequest: LaunchRequest? = null,
    onLaunchRequestHandled: () -> Unit = {},
    viewModel: DeckViewModel = viewModel(factory = DeckViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Aus einer Push-Nachricht: das Tierbaby mit seiner Nachricht zeigen, ggf. Namensdialog
    LaunchedEffect(launchRequest) {
        when (launchRequest) {
            is LaunchRequest.NamePrompt ->
                viewModel.onNamePromptRequested(launchRequest.animalId, launchRequest.message)
            is LaunchRequest.ShowAnimal ->
                viewModel.onShowAnimalRequested(launchRequest.animalId, launchRequest.message)
            null -> return@LaunchedEffect
        }
        onLaunchRequestHandled()
    }
    val context = LocalContext.current
    // Kann sich außerhalb der App ändern (Systemeinstellungen): bei jeder Rückkehr neu prüfen.
    var notificationsOn by remember { mutableStateOf(notificationsAllowed(context)) }
    LifecycleResumeEffect(Unit) {
        notificationsOn = notificationsAllowed(context)
        onPauseOrDispose {}
    }
    var permissionDialogOpen by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        // Ablehnung ist in Ordnung: die App läuft weiter, ein Hinweis erklärt den Weg zurück.
        permissionDialogOpen = false
        notificationsOn = notificationsAllowed(context)
    }
    var askedForPermission by rememberSaveable { mutableStateOf(false) }
    // Teilen: Die angetippte Karte bleibt gemerkt, bis das Teilen-Menü offen ist, auch über
    // einen Neuaufbau (z. B. Drehen) hinweg; dann wird neu gezeichnet. Bis dahin und kurz
    // danach (das Menü braucht einen Moment, bis es die App verdeckt) zählt jeder weitere
    // Tipp als Doppeltipp und öffnet kein zweites Menü.
    var pendingShareKey by rememberSaveable { mutableStateOf<Long?>(null) }
    var shareCooldown by remember { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(pendingShareKey) {
        val key = pendingShareKey ?: return@LaunchedEffect
        // Nur die Karte, die angetippt wurde; ist sie inzwischen weg, wird nichts geteilt.
        val card = uiState.topCard.takeIf { it.key == key }
        val letter = card?.letter
        if (card == null || letter == null) {
            pendingShareKey = null
            return@LaunchedEffect
        }
        val image = GreetingSharing.prepareImage(context, card.animal, card.hasHeart)
        // Erst öffnen, wenn die App sichtbar ist: Aus dem Hintergrund verwirft Android den
        // Start, das Teilen ginge sonst still verloren.
        lifecycle.withStarted {
            GreetingSharing.openChooser(context, image, letter)
            shareCooldown = true
            pendingShareKey = null
        }
    }
    LaunchedEffect(shareCooldown) {
        if (shareCooldown) {
            delay(SHARE_COOLDOWN_MS)
            shareCooldown = false
        }
    }
    // Beim Öffnen: abgelaufene Teilen-Bilder löschen (im Hintergrund, bremst den Start nicht)
    LaunchedEffect(Unit) { GreetingSharing.cleanUp(context) }
    val hintPrefs = remember { context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE) }
    var hintDismissed by remember {
        mutableStateOf(hintPrefs.getBoolean(KEY_HINT_DISMISSED, false))
    }
    val showHint = uiState.hasCuteAnimals && !notificationsOn && !permissionDialogOpen &&
        !hintDismissed

    DeckScreen(
        uiState = uiState,
        modifier = modifier,
        onCardSwiped = { direction ->
            viewModel.onCardSwiped(direction)
            val wantsPermission = direction == SwipeDirection.Right && !askedForPermission
            if (wantsPermission && needsNotificationPermission(context)) {
                askedForPermission = true
                permissionDialogOpen = true
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onHeartGiven = viewModel::onHeartGiven,
        onResetConfirmed = {
            // Wie bei der ersten Installation: auch der Hinweis darf wieder erscheinen.
            hintPrefs.edit().remove(KEY_HINT_DISMISSED).apply()
            hintDismissed = false
            viewModel.onResetConfirmed()
        },
        notificationHint = if (showHint) {
            NotificationHintActions(
                onEnable = { context.startActivity(notificationSettingsIntent(context)) },
                onDismiss = {
                    hintPrefs.edit().putBoolean(KEY_HINT_DISMISSED, true).apply()
                    hintDismissed = true
                },
            )
        } else {
            null
        },
        onGestureGiven = viewModel::onGestureGiven,
        onUndoCute = viewModel::onUndoCute,
        onUndoDismissed = viewModel::onUndoDismissed,
        onShareLetter = { card ->
            if (card.letter != null && pendingShareKey == null && !shareCooldown) {
                pendingShareKey = card.key
            }
        },
        nameActions = NameDialogActions(
            onSubmit = viewModel::onNameSubmitted,
            onDecline = viewModel::onNameDeclined,
            onAskLater = viewModel::onAskLater,
            onNeverAsk = viewModel::onNeverAskAgain,
            onDismiss = viewModel::onNamePromptDismissed,
        ),
    )
}

/**
 * Zustandslose Oberfläche (Unidirectional Data Flow): zeigt [uiState] an und meldet
 * Aktionen über [onCardSwiped] (rechts = süß), [onHeartGiven] und [onResetConfirmed].
 * [onShareLetter] meldet den Tipp auf das Teilen-Symbol eines Briefchens.
 * Nach dem Süßen zeigt eine Leiste „Rückgängig“ ([onUndoCute], abgelaufen: [onUndoDismissed]).
 * Konfetti und Herzchenregen sind reine UI-Effekte; bei „Animationen entfernen“ entfallen sie.
 * Die übrigen Compose-Animationen folgen der Systemeinstellung von selbst.
 */
@Composable
fun DeckScreen(
    uiState: DeckUiState,
    onCardSwiped: (SwipeDirection) -> Unit,
    onHeartGiven: () -> Unit,
    onResetConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    nameActions: NameDialogActions = NameDialogActions(),
    onGestureGiven: (animalId: String) -> Unit = {},
    onShareLetter: (CardUiState) -> Unit = {},
    notificationHint: NotificationHintActions? = null,
    onUndoCute: () -> Unit = {},
    onUndoDismissed: () -> Unit = {},
) {
    val palette = deckPalette()
    val context = LocalContext.current
    val density = LocalDensity.current
    val motion = remember { isMotionEnabled(context) }
    val particles = remember { ParticleSystem() }
    // Im Hintergrund: Teilchen verwerfen, damit weder Speicher noch Frames belegt bleiben
    LifecycleStartEffect(particles) {
        onStopOrDispose { particles.clear() }
    }
    val scope = rememberCoroutineScope()

    val top = uiState.topCard
    val swipe = with(density) {
        rememberSwipeCardState(
            key = top.key,
            thresholdPx = SWIPE_THRESHOLD.toPx(),
            liftPx = 40.dp.toPx(),
            hopPx = 14.dp.toPx(),
        )
    }
    val joy = rememberJoyState(top.key)
    var cardOrigin by remember { mutableStateOf(Offset.Zero) }
    var heartCenter by remember { mutableStateOf(Offset.Zero) }
    var screenWidth by remember { mutableFloatStateOf(1000f) }
    val snackbarHost = remember { SnackbarHostState() }
    val undoMessage = stringResource(R.string.cute_undo_message)
    val undoAction = stringResource(R.string.cute_undo_action)
    val currentOnUndo by rememberUpdatedState(onUndoCute)
    val currentOnUndoDismissed by rememberUpdatedState(onUndoDismissed)
    // Je Süßen einmal: Ein neues Süßen ersetzt die Leiste, ihr altes Angebot verfällt.
    LaunchedEffect(uiState.cuteUndo?.id) {
        if (uiState.cuteUndo == null) return@LaunchedEffect
        val result = snackbarHost.showSnackbar(
            message = undoMessage,
            actionLabel = undoAction,
            withDismissAction = false,
            duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) currentOnUndo() else currentOnUndoDismissed()
    }

    fun flyOut(direction: SwipeDirection) {
        val sign = if (direction == SwipeDirection.Right) 1f else -1f
        scope.launch {
            if (swipe.flyOut(sign, screenWidth * 1.3f)) onCardSwiped(direction)
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .background(palette.background)
            .onSizeChanged {
                screenWidth = it.width.toFloat()
                particles.setBounds(it.width.toFloat(), it.height.toFloat(), density.density)
            },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DeckHeader(palette, onResetConfirmed)
            if (notificationHint != null) NotificationHint(palette, notificationHint)

            BoxWithConstraints(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                val cardWidth: Dp =
                    minOf(maxWidth * 0.94f, 370.dp, maxHeight * 0.92f * CARD_RATIO)
                val cardSize = Modifier.size(cardWidth, cardWidth / CARD_RATIO)

                // Karte darunter: wächst mit, während die obere weggezogen wird
                key(uiState.underCard.key) {
                    AnimalCard(
                        card = uiState.underCard,
                        palette = palette,
                        animate = motion,
                        modifier = cardSize.graphicsLayer {
                            // Erst hier lesen: beim Ziehen wird nur neu gezeichnet
                            val p = abs(swipe.progress)
                            val s = 0.93f + 0.07f * p
                            scaleX = s
                            scaleY = s
                            translationY = (1f - p) * 16.dp.toPx()
                            rotationZ = (1f - p) * 2f
                        },
                    )
                }
                key(top.key) {
                    AnimalCard(
                        card = top,
                        palette = palette,
                        animate = motion,
                        swipeProgress = { swipe.progress },
                        joy = joy,
                        onGesture = { gesture ->
                            onGestureGiven(top.animal.id)
                            scope.launch { joy.play(gesture) }
                            scope.launch { swipe.celebrate() }
                        },
                        onShareLetter = { onShareLetter(top) },
                        modifier = cardSize
                            .onGloballyPositioned { cardOrigin = it.positionInRoot() }
                            .swipeable(
                                state = swipe,
                                onTap = { position ->
                                    val at = cardOrigin + position
                                    if (motion) particles.confetti(at.x, at.y)
                                    scope.launch { swipe.bounce() }
                                },
                                onFling = { right ->
                                    val direction =
                                        if (right) SwipeDirection.Right else SwipeDirection.Left
                                    flyOut(direction)
                                },
                                onSettle = { scope.launch { swipe.settle() } },
                            ),
                    )
                }
            }

            DeckControls(
                palette = palette,
                onNext = { flyOut(SwipeDirection.Left) },
                onCute = { flyOut(SwipeDirection.Right) },
                onHeart = {
                    if (motion) particles.hearts(heartCenter.x, heartCenter.y)
                    onHeartGiven()
                },
                onHeartPositioned = { heartCenter = it },
            )

            val seen = uiState.seenCount
            Text(
                text = pluralStringResource(
                    R.plurals.seen_count,
                    seen.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                    seen,
                ),
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
                color = palette.soft,
                fontSize = 14.sp,
            )
        }
        ParticleLayer(particles, Modifier.fillMaxSize())
        // „Süß gemerkt · Rückgängig“ unten, wie bei Android üblich; Wischen bleibt möglich
        SnackbarHost(
            hostState = snackbarHost,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }

    uiState.namePrompt?.let { prompt ->
        NameDialog(prompt = prompt, palette = palette, animate = motion, actions = nameActions)
    }
}

@Composable
private fun DeckHeader(palette: DeckPalette, onResetConfirmed: () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.app_name),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 18.dp, start = 56.dp, end = 56.dp),
            color = palette.ink,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        ResetMenu(
            palette = palette,
            onResetConfirmed = onResetConfirmed,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 12.dp, end = 4.dp),
        )
    }
    Text(
        text = stringResource(R.string.deck_hint),
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
        color = palette.soft,
        fontSize = 15.sp,
        textAlign = TextAlign.Center,
        lineHeight = 20.sp,
    )
}

@Composable
private fun DeckControls(
    palette: DeckPalette,
    onNext: () -> Unit,
    onCute: () -> Unit,
    onHeart: () -> Unit,
    onHeartPositioned: (Offset) -> Unit,
) {
    Row(
        Modifier.padding(top = 6.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundButton(60.dp, palette.card, stringResource(R.string.action_next), onNext) {
            Chevron(palette.ink, left = true)
        }
        RoundButton(
            size = 74.dp,
            color = palette.accent,
            label = stringResource(R.string.action_heart),
            onClick = onHeart,
            modifier = Modifier.onGloballyPositioned {
                val p = it.positionInRoot()
                onHeartPositioned(Offset(p.x + it.size.width / 2f, p.y))
            },
        ) { HeartIcon() }
        RoundButton(60.dp, palette.card, stringResource(R.string.action_cute), onCute) {
            CuteIcon(palette.ink)
        }
    }
}

@Composable
private fun NotificationHint(palette: DeckPalette, actions: NotificationHintActions) {
    Column(
        Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .fillMaxWidth()
            .background(palette.card, RoundedCornerShape(16.dp))
            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 2.dp),
    ) {
        Text(
            text = stringResource(R.string.notification_hint_text),
            color = palette.ink,
            fontSize = 14.sp,
            lineHeight = 19.sp,
        )
        Row(Modifier.align(Alignment.End)) {
            TextButton(onClick = actions.onDismiss) {
                Text(stringResource(R.string.notification_hint_dismiss), color = palette.soft)
            }
            TextButton(onClick = actions.onEnable) {
                Text(
                    stringResource(R.string.notification_hint_enable),
                    color = palette.accent,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** Erlaubnis da und Benachrichtigungen in den Systemeinstellungen nicht abgeschaltet. */
private fun notificationsAllowed(context: Context): Boolean =
    NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        !needsNotificationPermission(context)

/** Benachrichtigungs-Einstellungen genau dieser App; dort lässt sich alles einschalten. */
private fun notificationSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

private fun needsNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED

/** Systemeinstellung „Animationen entfernen“ respektieren. */
private fun isMotionEnabled(context: Context): Boolean =
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) > 0f

private const val UI_PREFS = "ui"
private const val KEY_HINT_DISMISSED = "notification_hint_dismissed"

/** Sperre nach dem Öffnen des Teilen-Menüs, bis es die App sicher verdeckt. */
internal const val SHARE_COOLDOWN_MS = 1_000L
private val SWIPE_THRESHOLD = 90.dp
private const val CARD_RATIO = 4f / 5.3f
