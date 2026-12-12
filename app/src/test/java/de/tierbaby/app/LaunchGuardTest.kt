package de.tierbaby.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    fun message_isCarriedAlong_andTrimmed() {
        assertEquals(
            LaunchRequest.ShowAnimal("welpi", "Wuff! Hab dich lieb."),
            MainActivity.parseLaunchRequest(
                entry,
                "welpi",
                "show_animal",
                "  Wuff! Hab dich lieb. ",
            ),
        )
        assertEquals(
            LaunchRequest.NamePrompt("kaetzchen", "Miau!"),
            MainActivity.parseLaunchRequest(entry, "kaetzchen", "name_prompt", "Miau!"),
        )
    }

    @Test
    fun blankOrTooLongMessage_isDropped_butAnimalStillShown() {
        val tooLong = "a".repeat(MainActivity.MAX_MESSAGE_LENGTH + 1)
        assertEquals(
            LaunchRequest.ShowAnimal("welpi"),
            MainActivity.parseLaunchRequest(entry, "welpi", "show_animal", tooLong),
        )
        assertEquals(
            LaunchRequest.ShowAnimal("welpi"),
            MainActivity.parseLaunchRequest(entry, "welpi", "show_animal", "   "),
        )
    }

    @Test
    fun message_atPublicEntry_isIgnored() {
        assertNull(MainActivity.parseLaunchRequest(main, "welpi", "show_animal", "Hallo"))
    }

    @Test
    fun entryName_matchesManifestAlias() {
        // .NotificationLaunch im Manifest wird gegen den Namespace aufgelöst
        assertEquals("de.tierbaby.app.NotificationLaunch", entry)
    }

    @Test
    fun message_ofExactlyMaxLength_isKept() {
        val exact = "a".repeat(MainActivity.MAX_MESSAGE_LENGTH)
        assertEquals(
            LaunchRequest.ShowAnimal("welpi", exact),
            MainActivity.parseLaunchRequest(entry, "welpi", "show_animal", exact),
        )
    }

    @Test
    fun message_isTrimmedBeforeLengthCheck() {
        val padded = "  " + "a".repeat(MainActivity.MAX_MESSAGE_LENGTH) + "  "
        assertEquals(
            LaunchRequest.NamePrompt("kaetzchen", "a".repeat(MainActivity.MAX_MESSAGE_LENGTH)),
            MainActivity.parseLaunchRequest(entry, "kaetzchen", "name_prompt", padded),
        )
    }

    @Test
    fun emptyMessage_isDropped() {
        assertEquals(
            LaunchRequest.NamePrompt("kaetzchen"),
            MainActivity.parseLaunchRequest(entry, "kaetzchen", "name_prompt", ""),
        )
    }

    @Test
    fun blankAnimalId_isIgnored() {
        assertNull(MainActivity.parseLaunchRequest(entry, "", "show_animal", "Hallo"))
        assertNull(MainActivity.parseLaunchRequest(entry, "  ", "name_prompt"))
    }

    @Test
    fun message_withUnknownKind_isIgnored() {
        assertNull(MainActivity.parseLaunchRequest(entry, "welpi", "other", "Hallo"))
    }

    @Test
    fun onlyTheNotificationEntry_isTrusted_beforeAnyExtraIsRead() {
        assertTrue(MainActivity.isNotificationEntry(MainActivity.NOTIFICATION_ENTRY))
        assertFalse(MainActivity.isNotificationEntry(MainActivity::class.java.name))
        assertFalse(MainActivity.isNotificationEntry(null))
    }
}
