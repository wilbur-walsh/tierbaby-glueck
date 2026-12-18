package de.tierbaby.app.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.SystemClock
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import de.tierbaby.app.data.model.ANIMALS
import de.tierbaby.app.data.model.Greeting
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidGreetingNotifierTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val notifier = AndroidGreetingNotifier(context)

    @Before
    fun grantPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    @After
    fun cleanUp() = notifier.cancelShown()

    /** Ersetzt die neue Nachricht eine ungelesene von gestern, soll sie trotzdem klingeln. */
    @Test
    fun replacementGreeting_alertsAgain() {
        assumeTrue("Benachrichtigungen sind am Gerät aus", notifier.canPost())

        notifier.post(Greeting(ANIMALS.first(), "Gestern", hasHeart = false))
        notifier.post(Greeting(ANIMALS.first(), "Heute", hasHeart = true))

        // Neuere Android-Versionen zeigen Benachrichtigungen verzögert an: kurz darauf warten.
        val manager = context.getSystemService(NotificationManager::class.java)
        var shown = manager.activeNotifications.singleOrNull()
        val deadline = SystemClock.uptimeMillis() + 5_000
        while (shown == null && SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(50)
            shown = manager.activeNotifications.singleOrNull()
        }
        assertNotNull(shown)
        assertEquals(
            "FLAG_ONLY_ALERT_ONCE würde die Ersatz-Nachricht stumm schalten",
            0,
            shown!!.notification.flags and Notification.FLAG_ONLY_ALERT_ONCE,
        )
    }
}
