package de.tierbaby.app.ui.licenses

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Die Liste ist von Hand gepflegt: Sie darf nicht leer sein und keine Dubletten oder Lücken
 * haben.
 */
class OpenSourceLibrariesTest {

    @Test
    fun list_isNotEmpty() {
        assertTrue(OPEN_SOURCE_LIBRARIES.isNotEmpty())
    }

    @Test
    fun names_areUnique_andNotBlank() {
        val names = OPEN_SOURCE_LIBRARIES.map { it.name }
        assertTrue(names.all { it.isNotBlank() })
        assertEquals(names.distinct(), names)
    }

    @Test
    fun everyEntry_hasCopyright_andApacheLicense() {
        OPEN_SOURCE_LIBRARIES.forEach {
            assertTrue("Copyright fehlt bei ${it.name}", it.copyright.isNotBlank())
            assertEquals("Apache License 2.0", it.license)
        }
    }

    @Test
    fun license_defaultsToApache() {
        assertEquals("Apache License 2.0", OssLibrary("X", "Y").license)
    }

    @Test
    fun coversMainDependencies() {
        val names = OPEN_SOURCE_LIBRARIES.joinToString("\n") { it.name }
        listOf("Kotlin Standard Library", "Compose Material 3", "AndroidX Room", "WorkManager")
            .forEach { assertTrue("$it fehlt", names.contains(it)) }
    }
}
