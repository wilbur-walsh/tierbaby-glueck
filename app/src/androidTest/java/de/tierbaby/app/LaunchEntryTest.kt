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

    private fun ComposeTestRule.onAllNodesWithTextCount(text: String): Int =
        onAllNodes(hasText(text)).fetchSemanticsNodes().size
}
