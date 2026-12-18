package de.tierbaby.app.ui.share

import android.app.Activity
import android.app.Instrumentation
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Resources
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.IntentCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.tierbaby.app.MainActivity
import de.tierbaby.app.data.model.ANIMALS
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GreetingSharingTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val animal = ANIMALS.first()

    @Test
    fun intent_withImage_carriesPictureAndOnlyTheMessage() {
        val image = Uri.parse("content://${GreetingSharing.authority(context)}/shared/x.png")
        val intent = GreetingSharing.createShareIntent(image, "Piep! Ich denk an dich.")

        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("image/png", intent.type)
        assertEquals("Piep! Ich denk an dich.", intent.getStringExtra(Intent.EXTRA_TEXT))
        val stream = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
        assertEquals(image, stream)
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals(image, intent.clipData?.getItemAt(0)?.uri)
        // Kein zusätzlicher Text: kein Betreff, kein Titel
        assertNull(intent.getStringExtra(Intent.EXTRA_SUBJECT))
        assertNull(intent.getStringExtra(Intent.EXTRA_TITLE))
    }

    @Test
    fun intent_withoutImage_sharesTextOnly() {
        val intent = GreetingSharing.createShareIntent(null, "Hallo du!")

        assertEquals("text/plain", intent.type)
        assertEquals("Hallo du!", intent.getStringExtra(Intent.EXTRA_TEXT))
        assertFalse(intent.hasExtra(Intent.EXTRA_STREAM))
    }

    @Test
    fun writeImage_createsReadablePng_viaFileProvider() {
        val uri = GreetingSharing.writeImage(context, animal, hasHeart = true)

        assertNotNull(uri)
        assertEquals(GreetingSharing.authority(context), uri!!.authority)
        val bitmap = context.contentResolver.openInputStream(uri)!!.use {
            BitmapFactory.decodeStream(it)
        }
        assertEquals(GreetingSharing.IMAGE_SIZE_PX, bitmap.width)
        assertEquals(GreetingSharing.IMAGE_SIZE_PX, bitmap.height)
    }

    @Test
    fun writeImage_keepsEarlierPictures_soAppsCanStillReadThem() {
        clearShareDir()
        val first = GreetingSharing.writeImage(context, ANIMALS[0], false, nowMillis = NOW)
        GreetingSharing.writeImage(context, ANIMALS[1], false, nowMillis = NOW + 1_000)

        // Das erste Bild ist noch lesbar, z. B. für einen offenen Mail-Entwurf
        assertNotNull(context.contentResolver.openInputStream(first!!)?.use { it.read() })
        assertEquals(2, shareFiles().size)
    }

    @Test
    fun writeImage_keepsAtMostThreePictures() {
        clearShareDir()
        repeat(5) { i ->
            GreetingSharing.writeImage(context, ANIMALS[i], false, nowMillis = NOW + i * 1_000L)
        }

        val names = shareFiles().map { it.name }.sorted()
        assertEquals(GreetingSharing.MAX_FILES, names.size)
        // Die drei neuesten bleiben
        val expected = (2..4).map { sharedImageName(ANIMALS[it].id, NOW + it * 1_000L) }
        assertEquals(expected.sorted(), names)
    }

    @Test
    fun writeImage_deletesPicturesOlderThanOneHour() {
        clearShareDir()
        GreetingSharing.writeImage(context, ANIMALS[0], false, nowMillis = NOW)
        val later = NOW + GreetingSharing.MAX_AGE_MS + 1
        GreetingSharing.writeImage(context, ANIMALS[1], false, nowMillis = later)

        assertEquals(listOf(sharedImageName(ANIMALS[1].id, later)), shareFiles().map { it.name })
    }

    @Test
    fun removeExpired_onAppStart_deletesOldAndKeepsFresh() {
        clearShareDir()
        val dir = GreetingSharing.shareDir(context).apply { mkdirs() }
        val old = File(dir, "alt.png").apply {
            writeText("x")
            setLastModified(NOW - GreetingSharing.MAX_AGE_MS - 1)
        }
        val fresh = File(dir, "frisch.png").apply {
            writeText("x")
            setLastModified(NOW - 1_000)
        }

        GreetingSharing.removeExpired(dir, NOW, keep = GreetingSharing.MAX_FILES)

        assertFalse(old.exists())
        assertTrue(fresh.exists())
    }

    @Test
    fun removeExpired_withoutFolder_doesNothing() {
        clearShareDir()
        GreetingSharing.shareDir(context).delete()

        GreetingSharing.removeExpired(GreetingSharing.shareDir(context), NOW, keep = 3)

        assertFalse(GreetingSharing.shareDir(context).exists())
    }

    @Test
    fun removeExpired_keepZero_deletesEverything_negativeKeepToo() {
        clearShareDir()
        val dir = GreetingSharing.shareDir(context).apply { mkdirs() }
        val a = File(dir, "a.png").apply { writeText("x"); setLastModified(NOW - 1) }
        val b = File(dir, "b.png").apply { writeText("x"); setLastModified(NOW - 2) }

        GreetingSharing.removeExpired(dir, NOW, keep = -5)

        assertFalse(a.exists())
        assertFalse(b.exists())
    }

    @Test
    fun removeExpired_ignoresSubfolders_andExactlyMaxAgeIsStillFresh() {
        clearShareDir()
        val dir = GreetingSharing.shareDir(context).apply { mkdirs() }
        val sub = File(dir, "unterordner").apply { mkdirs() }
        val edge = File(dir, "grenze.png").apply {
            writeText("x")
            setLastModified(NOW - GreetingSharing.MAX_AGE_MS)
        }

        GreetingSharing.removeExpired(dir, NOW, keep = 3)

        assertTrue(sub.isDirectory)
        assertTrue(edge.exists())
        sub.delete()
    }

    @Test
    fun cleanUp_deletesExpiredPictures_keepsFreshOnes() {
        clearShareDir()
        val dir = GreetingSharing.shareDir(context).apply { mkdirs() }
        val old = File(dir, "alt.png").apply {
            writeText("x")
            setLastModified(System.currentTimeMillis() - GreetingSharing.MAX_AGE_MS - 60_000)
        }
        val fresh = File(dir, "frisch.png").apply { writeText("x") }

        runBlocking { GreetingSharing.cleanUp(context) }

        assertFalse(old.exists())
        assertTrue(fresh.exists())
    }

    @Test
    fun cleanUp_withoutFolder_doesNothing() {
        clearShareDir()
        GreetingSharing.shareDir(context).delete()

        runBlocking { GreetingSharing.cleanUp(context) }

        assertFalse(GreetingSharing.shareDir(context).exists())
    }

    @Test
    fun writeImage_whenFolderCannotBeCreated_returnsNull() {
        clearShareDir()
        val dir = GreetingSharing.shareDir(context)
        dir.delete()
        dir.writeText("ich bin eine Datei, kein Ordner")
        try {
            assertNull(GreetingSharing.writeImage(context, animal, hasHeart = false))
        } finally {
            dir.delete()
        }
    }

    @Test
    fun writeImage_withUnknownAuthority_returnsNull() {
        clearShareDir()
        val foreign = object : ContextWrapper(context) {
            override fun getPackageName(): String = "de.tierbaby.unbekannt"
        }

        assertNull(GreetingSharing.writeImage(foreign, animal, hasHeart = false))
    }

    @Test
    fun writeImage_stampsFileWithShareTime() {
        clearShareDir()
        GreetingSharing.writeImage(context, animal, false, nowMillis = NOW)

        assertEquals(NOW, shareFiles().single().lastModified() / 1000 * 1000)
    }

    @Test
    fun share_withAppContext_opensChooserWithNewTaskFlag() {
        clearShareDir()
        val sent = mutableListOf<Intent>()
        val recording = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                sent += intent
            }
        }

        runBlocking { GreetingSharing.share(recording, animal, "Hallo!", hasHeart = true) }

        val chooser = sent.single()
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        assertTrue(chooser.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        val inner = IntentCompat.getParcelableExtra(
            chooser, Intent.EXTRA_INTENT, Intent::class.java,
        )!!
        assertEquals("image/png", inner.type)
        assertEquals("Hallo!", inner.getStringExtra(Intent.EXTRA_TEXT))
        assertEquals(1, shareFiles().size)
    }

    @Test
    fun share_withoutShareMenuOnDevice_doesNotCrash() {
        clearShareDir()
        val failing = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                throw ActivityNotFoundException("kein Teilen-Menü")
            }
        }

        runBlocking { GreetingSharing.share(failing, animal, "Hallo!", hasHeart = false) }
    }

    @Test
    fun share_fromActivity_doesNotAddNewTaskFlag() {
        clearShareDir()
        Intents.init()
        try {
            intending(hasAction(Intent.ACTION_CHOOSER))
                .respondWith(Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null))
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                var activity: Activity? = null
                scenario.onActivity { activity = it }

                runBlocking { GreetingSharing.share(activity!!, animal, "Hi", hasHeart = false) }

                val chooser = Intents.getIntents().first { it.action == Intent.ACTION_CHOOSER }
                assertEquals(0, chooser.flags and Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } finally {
            Intents.release()
        }
    }

    @Test
    fun prepareImage_success_returnsReadableUri() {
        clearShareDir()

        val uri = runBlocking { GreetingSharing.prepareImage(context, animal, hasHeart = true) }

        assertNotNull(uri)
        assertEquals(GreetingSharing.authority(context), uri!!.authority)
        assertEquals(1, shareFiles().size)
    }

    @Test
    fun prepareImage_whenWritingThrowsRuntimeException_returnsNullInsteadOfThrowing() {
        val broken = object : ContextWrapper(context) {
            override fun getCacheDir(): File = throw IllegalStateException("Cache kaputt")
        }

        assertNull(runBlocking { GreetingSharing.prepareImage(broken, animal, hasHeart = false) })
    }

    @Test
    fun prepareImage_whenOutOfMemory_returnsNullInsteadOfCrashing() {
        clearShareDir()
        val oom = object : ContextWrapper(context) {
            override fun getResources(): Resources = throw OutOfMemoryError("test")
        }

        assertNull(runBlocking { GreetingSharing.prepareImage(oom, animal, hasHeart = false) })
    }

    @Test
    fun prepareImage_whenCancelledWhileDrawing_rethrowsCancellation() {
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val blocking = object : ContextWrapper(context) {
            override fun getCacheDir(): File {
                started.countDown()
                release.await(10, TimeUnit.SECONDS)
                return super.getCacheDir()
            }
        }

        val result = runBlocking {
            val deferred = async(Dispatchers.Default) {
                runCatching { GreetingSharing.prepareImage(blocking, animal, hasHeart = false) }
            }
            assertTrue(started.await(10, TimeUnit.SECONDS))
            deferred.cancel()
            release.countDown()
            deferred.join()
            // Der Abbruch darf nicht zu "null" (nur Text teilen) umgedeutet werden
            runCatching { deferred.await() }
        }

        assertTrue(result.exceptionOrNull() is CancellationException)
    }

    @Test
    fun prepareImage_throwingCancellationException_isNotSwallowed() {
        val cancelling = object : ContextWrapper(context) {
            override fun getCacheDir(): File = throw CancellationException("abgebrochen")
        }

        val result = runCatching {
            runBlocking { GreetingSharing.prepareImage(cancelling, animal, hasHeart = false) }
        }

        assertTrue(result.exceptionOrNull() is CancellationException)
    }

    @Test
    fun openChooser_withoutImage_sharesPlainText() {
        val sent = mutableListOf<Intent>()
        val recording = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                sent += intent
            }
        }

        GreetingSharing.openChooser(recording, null, "Nur Text")

        val chooser = sent.single()
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        assertTrue(chooser.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        val inner = IntentCompat.getParcelableExtra(
            chooser, Intent.EXTRA_INTENT, Intent::class.java,
        )!!
        assertEquals("text/plain", inner.type)
        assertEquals("Nur Text", inner.getStringExtra(Intent.EXTRA_TEXT))
        assertFalse(inner.hasExtra(Intent.EXTRA_STREAM))
    }

    @Test
    fun openChooser_withoutShareMenuOnDevice_doesNotCrash() {
        val failing = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                throw ActivityNotFoundException("kein Teilen-Menü")
            }
        }

        GreetingSharing.openChooser(failing, null, "Hallo")
    }

    @Test
    fun share_whenImageFails_stillSharesTextOnly() {
        val sent = mutableListOf<Intent>()
        val broken = object : ContextWrapper(context) {
            override fun getCacheDir(): File = throw IllegalStateException("Cache kaputt")
            override fun startActivity(intent: Intent) {
                sent += intent
            }
        }

        runBlocking { GreetingSharing.share(broken, animal, "Hallo!", hasHeart = false) }

        val inner = IntentCompat.getParcelableExtra(
            sent.single(), Intent.EXTRA_INTENT, Intent::class.java,
        )!!
        assertEquals("text/plain", inner.type)
        assertEquals("Hallo!", inner.getStringExtra(Intent.EXTRA_TEXT))
    }

    private fun shareFiles(): List<File> =
        GreetingSharing.shareDir(context).listFiles()?.toList().orEmpty()

    private fun clearShareDir() {
        GreetingSharing.shareDir(context).listFiles()?.forEach { it.delete() }
    }

    private companion object {
        /** Fester Zeitpunkt, damit Alter und Namen vorhersagbar sind. */
        const val NOW = 1_765_790_000_000L
    }
}
