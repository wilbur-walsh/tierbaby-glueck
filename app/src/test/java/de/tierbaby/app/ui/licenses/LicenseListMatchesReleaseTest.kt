package de.tierbaby.app.ui.licenses

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gleicht die Lizenzliste mit den Modulen ab, die Gradle tatsächlich in den Release-Build
 * packt (Task `writeReleaseModules`). Schlägt fehl, wenn ein neues Modul dazukommt oder ein
 * Eintrag nichts mehr abdeckt, z. B. nach einem Versions-Update.
 */
class LicenseListMatchesReleaseTest {

    private val releaseModules: List<String> = File(
        checkNotNull(System.getProperty("oss.releaseModules")) {
            "Systemeigenschaft oss.releaseModules fehlt (siehe app/build.gradle.kts)"
        },
    ).readLines().filter { it.isNotBlank() }

    private val patterns = OPEN_SOURCE_LIBRARIES.flatMap { library ->
        library.modules.map { library.name to it }
    }

    @Test
    fun releaseModules_wereFound() {
        assertTrue("Keine Module gelesen", releaseModules.size > 10)
    }

    @Test
    fun everyReleaseModule_isListed() {
        val missing = releaseModules.filter { module ->
            patterns.none { matches(it.second, module) }
        }
        assertTrue(
            "In der Lizenzliste fehlen (OPEN_SOURCE_LIBRARIES ergänzen):\n" +
                missing.joinToString("\n"),
            missing.isEmpty(),
        )
    }

    @Test
    fun everyListEntry_coversAModule() {
        val stale = patterns.filter { (_, pattern) -> releaseModules.none { matches(pattern, it) } }
        assertTrue(
            "Diese Einträge decken kein ausgeliefertes Modul mehr ab:\n" +
                stale.joinToString("\n") { "${it.first}: ${it.second}" },
            stale.isEmpty(),
        )
    }

    @Test
    fun everyListEntry_declaresModules() {
        val without = OPEN_SOURCE_LIBRARIES.filter { it.modules.isEmpty() }.map { it.name }
        assertTrue("Ohne modules: $without", without.isEmpty())
    }

    /** `gruppe`, `gruppe:modul` oder `gruppe:präfix*`. */
    private fun matches(pattern: String, module: String): Boolean {
        val group = module.substringBefore(':')
        return when {
            ':' !in pattern -> group == pattern
            pattern.endsWith("*") -> module.startsWith(pattern.dropLast(1))
            else -> module == pattern
        }
    }
}
