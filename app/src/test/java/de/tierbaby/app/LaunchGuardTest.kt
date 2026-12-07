package de.tierbaby.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Nur die eigenen Push-Nachrichten dürfen Namensdialog oder Tierbaby öffnen. */
class LaunchGuardTest {

    private val entry = MainActivity.NOTIFICATION_ENTRY
    private val main = MainActivity::class.java.name

    @Test
    fun viaNotificationEntry_isAccepted() {
        assertEquals(
            LaunchRequest.NamePrompt("kaetzchen"),
            MainActivity.parseLaunchRequest(entry, "kaetzchen", "name_prompt"),
        )
        assertEquals(
            LaunchRequest.ShowAnimal("welpi"),
            MainActivity.parseLaunchRequest(entry, "welpi", "show_animal"),
        )
    }

    @Test
    fun sameExtras_atPublicEntry_areIgnored() {
        assertNull(MainActivity.parseLaunchRequest(main, "kaetzchen", "name_prompt"))
        assertNull(MainActivity.parseLaunchRequest(null, "kaetzchen", "name_prompt"))
    }

    @Test
    fun incompleteOrUnknownRequest_isIgnored() {
        assertNull(MainActivity.parseLaunchRequest(entry, null, "name_prompt"))
        assertNull(MainActivity.parseLaunchRequest(entry, "kaetzchen", null))
        assertNull(MainActivity.parseLaunchRequest(entry, "kaetzchen", "delete_everything"))
    }

    @Test
    fun entryName_matchesManifestAlias() {
        // .NotificationLaunch im Manifest wird gegen den Namespace aufgelöst
        assertEquals("de.tierbaby.app.NotificationLaunch", entry)
    }
}
