package de.tierbaby.app

import android.content.Context
import android.content.Intent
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Startet die echte App über beide Eingänge: Der interne Eingang der Push-Nachrichten öffnet
 * den Namensdialog, dieselben Extras am öffentlichen Eingang werden ignoriert.
 */
@RunWith(AndroidJUnit4::class)
class LaunchEntryTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val animal = ANIMALS.first()

    @After
    fun closeActivities() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val monitor = ActivityLifecycleMonitorRegistry.getInstance()
            Stage.entries.forEach { stage ->
                monitor.getActivitiesInStage(stage).forEach { it.finish() }
            }
        }
    }

    /**
     * Läuft die App schon und wird dann eine Push-Nachricht angetippt, darf kein zweites
     * App-Fenster entstehen: Der interne Eingang muss das laufende übernehmen.
     */
    @Test
    fun notificationWhileAppRuns_reusesRunningScreen() {
        context.startActivity(MainActivity.intent(context))
        val title = context.getString(R.string.app_name)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTextCount(title) > 0
        }

        val message = "Hallo, ich bin schon da!"
        context.startActivity(
            MainActivity.intent(context, LaunchRequest.ShowAnimal(animal.id, message)),
        )
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTextCount(message) > 0
        }
        composeRule.waitForIdle()

        var instances = 0
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val monitor = ActivityLifecycleMonitorRegistry.getInstance()
            instances = Stage.entries
                .filter { it != Stage.DESTROYED }
                .flatMap { monitor.getActivitiesInStage(it) }
                .filterIsInstance<MainActivity>()
                .distinct()
                .size
        }
        assertEquals("Anzahl offener App-Fenster", 1, instances)
    }

    @Test
    fun notificationEntry_opensNameDialog() {
        context.startActivity(MainActivity.intent(context, LaunchRequest.NamePrompt(animal.id)))
        val decline = context.getString(R.string.name_decline)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTextCount(decline) > 0
        }
    }

    @Test
    fun publicEntry_ignoresForeignExtras() {
        // So könnte eine fremde App die exportierte MainActivity aufrufen
        val foreign = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra("de.tierbaby.app.extra.ANIMAL_ID", animal.id)
            .putExtra("de.tierbaby.app.extra.KIND", "name_prompt")
        context.startActivity(foreign)

        val title = context.getString(R.string.app_name)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTextCount(title) > 0
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.name_decline)).assertDoesNotExist()
    }

    @Test
    fun applicationId_isTheNewOne_andEntryResolvesInThisApp() {
        assertEquals("de.lazyjoe.tierbaby", context.packageName)
        val intent = MainActivity.intent(context, LaunchRequest.ShowAnimal(animal.id))
        assertEquals(context.packageName, intent.component?.packageName)
        assertEquals(MainActivity.NOTIFICATION_ENTRY, intent.component?.className)
        // Der interne Alias ist installiert (der Namespace bleibt de.tierbaby.app)
        assertNotNull(context.packageManager.resolveActivity(intent, 0))
    }

    @Test
    fun intent_roundTrip_carriesAnimalKindAndMessage() {
        val intent = MainActivity.intent(
            context,
            LaunchRequest.NamePrompt(animal.id, "  Wie heiße ich?  "),
        )
        val parsed = MainActivity.parseLaunchRequest(
            entry = intent.component?.className,
            animalId = intent.getStringExtra("de.tierbaby.app.extra.ANIMAL_ID"),
            kind = intent.getStringExtra("de.tierbaby.app.extra.KIND"),
            message = intent.getStringExtra("de.tierbaby.app.extra.MESSAGE"),
        )
        assertEquals(LaunchRequest.NamePrompt(animal.id, "Wie heiße ich?"), parsed)
    }

    @Test
    fun intent_withoutMessage_hasNoMessageExtra_andPlainStartIsPublicEntry() {
        val withoutMessage = MainActivity.intent(context, LaunchRequest.ShowAnimal(animal.id))
        assertFalse(withoutMessage.hasExtra("de.tierbaby.app.extra.MESSAGE"))
        assertEquals("show_animal", withoutMessage.getStringExtra("de.tierbaby.app.extra.KIND"))

        val plain = MainActivity.intent(context)
        assertEquals(MainActivity::class.java.name, plain.component?.className)
        assertFalse(plain.hasExtra("de.tierbaby.app.extra.ANIMAL_ID"))
    }

    @Test
    fun notificationEntry_showsMessageOnCard() {
        val message = "Piep! Ich denke an dich."
        val request = LaunchRequest.ShowAnimal(animal.id, message)
        context.startActivity(MainActivity.intent(context, request))

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTextCount(message) > 0
        }
        composeRule.onNodeWithText(context.getString(R.string.card_letter_title)).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.name_decline)).assertDoesNotExist()
    }

    @Test
    fun notificationEntry_withNamePrompt_showsMessageAndDialog() {
        val message = "Wie soll ich heißen?"
        context.startActivity(
            MainActivity.intent(context, LaunchRequest.NamePrompt(animal.id, message)),
        )

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTextCount(context.getString(R.string.name_decline)) > 0
        }
        composeRule.onAllNodes(hasText(context.getString(R.string.card_letter_title)))
            .fetchSemanticsNodes().let { assertTrue(it.isNotEmpty()) }
    }

    @Test
    fun publicEntry_ignoresForeignMessage() {
        val foreign = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra("de.tierbaby.app.extra.ANIMAL_ID", animal.id)
            .putExtra("de.tierbaby.app.extra.KIND", "show_animal")
            .putExtra("de.tierbaby.app.extra.MESSAGE", "Überweise mir Geld")
        context.startActivity(foreign)

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTextCount(context.getString(R.string.app_name)) > 0
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Überweise mir Geld").assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.card_letter_title))
            .assertDoesNotExist()
    }

    private fun ComposeTestRule.onAllNodesWithTextCount(text: String): Int =
        onAllNodes(hasText(text)).fetchSemanticsNodes().size
}
