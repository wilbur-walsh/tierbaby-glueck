package de.tierbaby.app.ui.licenses

import android.content.res.Resources
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LicenseTextTest {

    private val fallback = "nicht verfügbar"

    @Test
    fun readableFile_isLoadedAndReflowed() {
        val text = loadLicenseText(fallback) {
            "Erste Zeile\nzweite Zeile\n\nNeuer Absatz".byteInputStream()
        }
        assertTrue(text.contains("Erste Zeile zweite Zeile"))
        assertTrue(text.contains("Neuer Absatz"))
    }

    @Test
    fun missingResource_showsFallbackInsteadOfCrashing() {
        val text = loadLicenseText(fallback) { throw Resources.NotFoundException() }
        assertEquals(fallback, text)
    }

    @Test
    fun readError_showsFallbackInsteadOfCrashing() {
        val text = loadLicenseText(fallback) { throw IOException("kaputt") }
        assertEquals(fallback, text)
    }
}
