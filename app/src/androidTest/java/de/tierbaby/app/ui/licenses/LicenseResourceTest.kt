package de.tierbaby.app.ui.licenses

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.tierbaby.app.R
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Der Lizenztext muss mit der App ausgeliefert und lesbar sein (Pflicht der Apache-Lizenz). */
@RunWith(AndroidJUnit4::class)
class LicenseResourceTest {

    @Test
    fun apacheLicenseText_isReadableOnDevice() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val text = context.resources.openRawResource(R.raw.apache_license_2_0)
            .bufferedReader().use { it.readText() }

        assertTrue(text.contains("Apache License"))
        assertTrue(text.contains("Version 2.0"))
        assertTrue(text.contains("TERMS AND CONDITIONS"))
        assertTrue("Text zu kurz: ${text.length}", text.length > 10_000)
    }
}
