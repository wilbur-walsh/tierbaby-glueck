package de.tierbaby.app.ui.share

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.VerificationModes.times
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtraWithKey
import androidx.test.espresso.intent.matcher.IntentMatchers.hasType
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import de.tierbaby.app.LaunchRequest
import de.tierbaby.app.MainActivity
import de.tierbaby.app.R
import de.tierbaby.app.data.model.ANIMALS
import de.tierbaby.app.ui.deck.SHARE_COOLDOWN_MS
import org.hamcrest.CoreMatchers.allOf
import org.hamcrest.CoreMatchers.not
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Ende-zu-Ende in der echten App: Push-Nachricht antippen, Teilen-Symbol antippen.
 *
 * Das Teilen-Menü wird abgefangen (Espresso-Intents): Es öffnet sich nicht, keine andere App
 * bekommt etwas, es wird nichts verschickt. Geprüft wird nur, was die App verschicken würde.
 */
@RunWith(AndroidJUnit4::class)
class ShareFlowTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val animal = ANIMALS.first()
    private val message = "Piep! Ich denke an dich."
    private val shareLabel = context.getString(R.string.action_share_letter)

    @Before
    fun stubShareMenu() {
        Intents.init()
        intending(hasAction(Intent.ACTION_CHOOSER))
            .respondWith(Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null))
    }

    @After
    fun tearDown() {
        Intents.release()
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val monitor = ActivityLifecycleMonitorRegistry.getInstance()
            Stage.entries.forEach { stage ->
                monitor.getActivitiesInStage(stage).forEach { it.finish() }
            }
        }
    }

    @Test
    fun shareSymbol_opensShareMenu_withPictureAndMessageOnly() {
        openLetterFromNotification()

        composeRule.onNodeWithContentDescription(shareLabel).performClick()
        waitForShareMenus(1)

        intended(
            allOf(
                hasAction(Intent.ACTION_CHOOSER),
                // Kein eigener Titel im Teilen-Menü
                not(hasExtraWithKey(Intent.EXTRA_TITLE)),
                hasExtra(
                    Intent.EXTRA_INTENT,
                    allOf(
                        hasAction(Intent.ACTION_SEND),
                        hasType("image/png"),
                        hasExtraWithKey(Intent.EXTRA_STREAM),
                        // Genau der Gruß, kein zusätzlicher Text
                        hasExtra(Intent.EXTRA_TEXT, message),
                        not(hasExtraWithKey(Intent.EXTRA_SUBJECT)),
                    ),
                ),
            ),
        )
    }

    @Test
    fun tapRightAfterMenuOpened_isIgnoredDuringCooldown_thenWorksAgain() {
        openLetterFromNotification()
        val share = composeRule.onNodeWithContentDescription(shareLabel)

        share.performClick()
        waitForShareMenus(1)
        // Zweiter Tipp direkt nach dem Menü-Start: liegt innerhalb der Sperre
        share.performClick()
        composeRule.waitForIdle()
        intended(hasAction(Intent.ACTION_CHOOSER), times(1))

        // Nach der Sperre ist Teilen wieder möglich (Sperre hängt nicht fest)
        SystemClock.sleep(SHARE_COOLDOWN_MS + COOLDOWN_MARGIN_MS)
        composeRule.mainClock.advanceTimeBy(SHARE_COOLDOWN_MS + COOLDOWN_MARGIN_MS)
        composeRule.waitForIdle()
        share.performClick()
        waitForShareMenus(2)
        intended(hasAction(Intent.ACTION_CHOOSER), times(2))
    }

    @Test
    fun doubleTapInOneGesture_opensShareMenuOnlyOnce() {
        openLetterFromNotification()

        composeRule.onNodeWithContentDescription(shareLabel).performTouchInput {
            click()
            click()
        }
        waitForShareMenus(1)
        composeRule.waitForIdle()

        // Beide Tipps fallen in "Bild wird gezeichnet" oder in die Sperre danach
        intended(hasAction(Intent.ACTION_CHOOSER), times(1))
    }

    @Test
    fun recreateRightAfterTap_opensExactlyOneShareMenu() {
        val request = LaunchRequest.ShowAnimal(animal.id, message)
        val launch = MainActivity.intent(context, request)
        ActivityScenario.launch<MainActivity>(launch).use { scenario ->
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodesWithContentDescription(shareLabel)
                    .fetchSemanticsNodes().isNotEmpty()
            }

            composeRule.onNodeWithContentDescription(shareLabel).performClick()
            scenario.recreate()
            waitForShareMenus(1)
            // Sperre abwarten: ein zweites Menü käme sonst spätestens jetzt
            SystemClock.sleep(SHARE_COOLDOWN_MS + COOLDOWN_MARGIN_MS)
            composeRule.waitForIdle()

            intended(hasAction(Intent.ACTION_CHOOSER), times(1))
            intended(
                hasExtra(
                    Intent.EXTRA_INTENT,
                    allOf(hasType("image/png"), hasExtra(Intent.EXTRA_TEXT, message)),
                ),
                times(1),
            )
        }
    }

    private fun openLetterFromNotification() {
        val request = LaunchRequest.ShowAnimal(animal.id, message)
        context.startActivity(MainActivity.intent(context, request))
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription(shareLabel)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForShareMenus(count: Int) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            Intents.getIntents().count { it.action == Intent.ACTION_CHOOSER } >= count
        }
    }

    private companion object {
        const val COOLDOWN_MARGIN_MS = 500L
    }
}
