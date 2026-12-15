package de.tierbaby.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import de.tierbaby.app.data.model.ANIMALS
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Fehlerfall „Push auf dem Sperrbildschirm angetippt“: Nach dem Entsperren baut Android die
 * App oft neu auf (Format- oder Größenwechsel), bevor sie den Wunsch anzeigen konnte. Der
 * Wunsch darf dabei nicht verloren gehen – und ein bereits angezeigter nicht wiederkommen.
 */
@RunWith(AndroidJUnit4::class)
class LaunchRecreationTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val animal = ANIMALS[2]

    @After
    fun closeActivities() {
        instrumentation.runOnMainSync {
            val monitor = ActivityLifecycleMonitorRegistry.getInstance()
            Stage.entries.forEach { stage ->
                monitor.getActivitiesInStage(stage).forEach { it.finish() }
            }
        }
    }

    /**
     * Kern des Fehlers, ohne Zufall: Wunsch kommt an und der Zustand wird gesichert, beides im
     * selben Schritt – die Oberfläche hatte also keine Gelegenheit, ihn anzuzeigen.
     */
    @Test
    fun pendingRequest_isSavedForRecreation() {
        openApp()
        val request = LaunchRequest.ShowAnimal(animal.id, "Ich war hinter dem Sperrbildschirm")
        val saved = Bundle()

        instrumentation.runOnMainSync {
            val activity = resumedActivity()
            instrumentation.callActivityOnNewIntent(activity, MainActivity.intent(context, request))
            instrumentation.callActivityOnSaveInstanceState(activity, saved)
        }

        assertEquals(request, MainActivity.restoreLaunchRequest(saved))
    }

    /**
     * Ende-zu-Ende: Antippen, sofort Neuaufbau – danach Tierbaby und Nachricht oben. Zeigt die
     * App den Wunsch zufällig noch vor dem Neuaufbau an, stimmt das Ergebnis ebenfalls (dann
     * hält ihn das ViewModel). Den Fehler selbst fängt [pendingRequest_isSavedForRecreation].
     */
    @Test
    fun recreatedRightAfterTap_stillShowsAnimalAndMessage() {
        openApp()
        val message = "Hallo nach dem Entsperren!"
        val request = LaunchRequest.ShowAnimal(animal.id, message)

        instrumentation.runOnMainSync {
            val activity = resumedActivity()
            instrumentation.callActivityOnNewIntent(activity, MainActivity.intent(context, request))
            activity.recreate()
        }

        waitForText(message)
        composeRule.onNodeWithText(context.getString(R.string.card_letter_title)).assertExists()
    }

    /** Die Namensfrage übersteht den Neuaufbau ebenso: Dialog und Nachricht sind da. */
    @Test
    fun recreatedRightAfterNamePromptTap_stillOpensDialog() {
        openApp()
        val message = "Magst du mir einen Namen geben?"
        val request = LaunchRequest.NamePrompt(animal.id, message)

        instrumentation.runOnMainSync {
            val activity = resumedActivity()
            instrumentation.callActivityOnNewIntent(activity, MainActivity.intent(context, request))
            activity.recreate()
        }

        waitForText(context.getString(R.string.name_decline))
        composeRule.onNodeWithText(message).assertExists()
    }

    /** Ein angezeigter Wunsch wird nicht mehr gesichert: Drehen spielt ihn nicht erneut ab. */
    @Test
    fun shownRequest_isNotSavedAgain() {
        val message = "Schon gelesen"
        context.startActivity(
            MainActivity.intent(context, LaunchRequest.ShowAnimal(animal.id, message)),
        )
        waitForText(message)
        composeRule.waitForIdle()
        val saved = Bundle()

        instrumentation.runOnMainSync {
            instrumentation.callActivityOnSaveInstanceState(resumedActivity(), saved)
        }

        assertNull(MainActivity.restoreLaunchRequest(saved))
    }

    /** Nach dem Anzeigen hält das ViewModel Tierbaby und Nachricht, auch über einen Neuaufbau. */
    @Test
    fun shownRequest_staysAfterRecreation() {
        val message = "Ich bleibe oben"
        context.startActivity(
            MainActivity.intent(context, LaunchRequest.ShowAnimal(animal.id, message)),
        )
        waitForText(message)
        composeRule.waitForIdle()

        instrumentation.runOnMainSync { resumedActivity().recreate() }

        waitForText(message)
    }

    /**
     * Wiedereröffnen aus „Zuletzt verwendet“ (z. B. nach einem Neustart des Handys): Android
     * wiederholt den alten Push-Aufruf. Der alte Gruß darf nicht wieder erscheinen.
     */
    @Test
    fun replayFromRecents_ignoresOldGreeting() {
        val oldMessage = "Gruß von gestern"
        val replay = MainActivity.intent(context, LaunchRequest.ShowAnimal(animal.id, oldMessage))
            .addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        context.startActivity(replay)

        waitForText(context.getString(R.string.app_name))
        composeRule.waitForIdle()
        composeRule.onNodeWithText(oldMessage).assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.card_letter_title))
            .assertDoesNotExist()
    }

    /** Dasselbe für die Namensfrage: kein alter Namensdialog. */
    @Test
    fun replayFromRecents_ignoresOldNamePrompt() {
        val replay = MainActivity.intent(context, LaunchRequest.NamePrompt(animal.id))
            .addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        context.startActivity(replay)

        waitForText(context.getString(R.string.app_name))
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.name_decline)).assertDoesNotExist()
    }

    @Test
    fun saveAndRestore_roundTrip_bothKinds() {
        val show = LaunchRequest.ShowAnimal(animal.id, "Piep")
        val prompt = LaunchRequest.NamePrompt(animal.id)

        val savedShow = Bundle().also { MainActivity.saveLaunchRequest(it, show) }
        val savedPrompt = Bundle().also { MainActivity.saveLaunchRequest(it, prompt) }

        assertEquals(show, MainActivity.restoreLaunchRequest(savedShow))
        assertEquals(prompt, MainActivity.restoreLaunchRequest(savedPrompt))
    }

    @Test
    fun restore_withoutSavedRequest_isNull() {
        assertNull(MainActivity.restoreLaunchRequest(null))
        assertNull(MainActivity.restoreLaunchRequest(Bundle()))
    }

    @Test
    fun restore_checksLikeANotification() {
        // Zu lange Nachricht: Tierbaby ja, Nachricht nein – wie beim Antippen selbst
        val tooLong = "a".repeat(MainActivity.MAX_MESSAGE_LENGTH + 1)
        val saved = Bundle().also {
            MainActivity.saveLaunchRequest(it, LaunchRequest.ShowAnimal(animal.id, tooLong))
        }

        assertEquals(LaunchRequest.ShowAnimal(animal.id), MainActivity.restoreLaunchRequest(saved))
    }

    private fun openApp() {
        context.startActivity(MainActivity.intent(context))
        waitForText(context.getString(R.string.app_name))
        composeRule.waitForIdle()
    }

    private fun resumedActivity(): MainActivity =
        ActivityLifecycleMonitorRegistry.getInstance()
            .getActivitiesInStage(Stage.RESUMED)
            .filterIsInstance<MainActivity>()
            .single()

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTextCount(text) > 0
        }
    }

    private fun ComposeTestRule.onAllNodesWithTextCount(text: String): Int =
        onAllNodes(hasText(text)).fetchSemanticsNodes().size
}
