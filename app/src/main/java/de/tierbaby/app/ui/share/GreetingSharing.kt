package de.tierbaby.app.ui.share

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import de.tierbaby.app.data.model.Animal
import de.tierbaby.app.ui.components.renderAnimalBitmap
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Teilt einen Tierbaby-Gruß über das Teilen-Menü von Android: das gezeichnete Tierbaby als
 * Bild und den Grußtext, sonst nichts – kein App-Name, kein Link, keine Überschrift.
 *
 * Das Bild liegt nur kurz im Cache (Ordner [SHARE_DIR]) und wird über den FileProvider
 * freigegeben; die empfangende App bekommt nur Leserechte für genau diese Datei. Es braucht
 * keine Speicher-Berechtigung und kein Internet.
 *
 * Aufbewahrung: höchstens [MAX_FILES] Bilder und keines länger als [MAX_AGE_MS]. Jedes Bild
 * hat einen eigenen Namen, damit ein neues Teilen kein früheres zerstört, das eine App (z. B.
 * ein offener Mail-Entwurf) erst später liest. Aufgeräumt wird bei jedem Teilen und beim
 * Öffnen der App ([cleanUp]); den Cache darf Android außerdem jederzeit selbst leeren.
 */
object GreetingSharing {

    /** Unterordner im Cache; passt zu `res/xml/share_paths.xml`. */
    internal const val SHARE_DIR = "shared"

    /** Gut scharf in Chats; als flache Zeichnung bleibt das PNG klein. */
    internal const val IMAGE_SIZE_PX = 1024

    /** Älter als eine Stunde: wird gelöscht. Reicht für Apps, die das Bild später lesen. */
    internal const val MAX_AGE_MS = 60L * 60L * 1000L

    /** Höchstens so viele Bilder gleichzeitig, auch wenn kurz hintereinander geteilt wird. */
    internal const val MAX_FILES = 3

    private const val TAG = "GreetingSharing"

    /** Öffnet das Teilen-Menü. Das Bild wird abseits des Main-Threads gezeichnet. */
    suspend fun share(context: Context, animal: Animal, message: String, hasHeart: Boolean) {
        openChooser(context, prepareImage(context, animal, hasHeart), message)
    }

    /**
     * Zeichnet das Bild abseits des Main-Threads und gibt die freigegebene Adresse zurück.
     * Jeder Fehler (auch zu wenig Speicher) ergibt null statt eines Absturzes: Dann wird
     * wenigstens der Gruß als Text geteilt. Ein Abbruch der Coroutine wird weitergereicht.
     */
    suspend fun prepareImage(context: Context, animal: Animal, hasHeart: Boolean): Uri? = try {
        withContext(Dispatchers.IO) { writeImage(context, animal, hasHeart) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Bild zum Teilen konnte nicht erstellt werden", e)
        null
    } catch (e: OutOfMemoryError) {
        Log.w(TAG, "Zu wenig Speicher für das Bild zum Teilen", e)
        null
    }

    /** Öffnet das Teilen-Menü mit [image] (falls vorhanden) und dem Grußtext. Main-Thread. */
    fun openChooser(context: Context, image: Uri?, message: String) {
        // Ohne Titel: Android zeigt seine eigene Überschrift, die App fügt keinen Text hinzu.
        val chooser = Intent.createChooser(createShareIntent(image, message), null)
        if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(chooser)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "Kein Teilen-Menü verfügbar", e)
        }
    }

    /**
     * Der Teilen-Auftrag: Grußtext als Text, das Bild (falls vorhanden) als Anhang.
     * Klappt das Bild nicht, wird wenigstens der Gruß als reiner Text geteilt.
     */
    fun createShareIntent(image: Uri?, message: String): Intent =
        Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_TEXT, message)
            if (image != null) {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, image)
                // Vorschau im Teilen-Menü und Leserecht für die gewählte App
                clipData = ClipData.newRawUri("", image)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
        }

    /** Beim Öffnen der App: abgelaufene Bilder im Hintergrund löschen. */
    suspend fun cleanUp(context: Context) {
        withContext(Dispatchers.IO) {
            removeExpired(shareDir(context), System.currentTimeMillis(), keep = MAX_FILES)
        }
    }

    /**
     * Zeichnet das Tierbaby als PNG in den Cache und gibt die freigegebene Adresse zurück,
     * bei einem Fehler null. Räumt vorher auf, sodass danach höchstens [MAX_FILES] Bilder da
     * sind und keines älter als [MAX_AGE_MS].
     */
    internal fun writeImage(
        context: Context,
        animal: Animal,
        hasHeart: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
    ): Uri? = try {
        val dir = shareDir(context).apply { mkdirs() }
        removeExpired(dir, nowMillis, keep = MAX_FILES - 1) // Platz für das neue Bild
        val file = File(dir, sharedImageName(animal.id, nowMillis))
        val density = context.resources.displayMetrics.density
        val bitmap = renderAnimalBitmap(animal, IMAGE_SIZE_PX, hasHeart, density)
        try {
            file.outputStream().use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw IOException("PNG konnte nicht geschrieben werden")
                }
            }
        } finally {
            bitmap.recycle() // 4 MB sofort freigeben, das PNG liegt jetzt in der Datei
        }
        file.setLastModified(nowMillis) // Alter zählt ab dem Teilen
        FileProvider.getUriForFile(context, authority(context), file)
    } catch (e: IOException) {
        Log.w(TAG, "Bild zum Teilen konnte nicht erstellt werden", e)
        null
    } catch (e: IllegalArgumentException) {
        Log.w(TAG, "Bild zum Teilen konnte nicht freigegeben werden", e)
        null
    }

    /** Muss zur `authorities`-Angabe des FileProviders im Manifest passen. */
    fun authority(context: Context): String = "${context.packageName}.fileprovider"

    internal fun shareDir(context: Context): File = File(context.cacheDir, SHARE_DIR)

    /**
     * Löscht Bilder, die älter als [MAX_AGE_MS] sind, und danach die ältesten, bis höchstens
     * [keep] übrig bleiben. Fehlt der Ordner, gibt es nichts zu tun.
     */
    internal fun removeExpired(dir: File, nowMillis: Long, keep: Int) {
        val files = dir.listFiles()?.filter { it.isFile } ?: return
        val (expired, fresh) = files.partition { nowMillis - it.lastModified() > MAX_AGE_MS }
        expired.forEach { it.delete() }
        fresh.sortedByDescending { it.lastModified() }
            .drop(keep.coerceAtLeast(0))
            .forEach { it.delete() }
    }
}

/**
 * Dateiname des geteilten Bilds, z. B. „tierbaby-kaetzchen-1765790000000.png“. Der
 * Zeitstempel macht jeden Namen eindeutig. Aus der ID nur Kleinbuchstaben, Ziffern, „-“
 * und „_“, höchstens 40 Zeichen: sicher für jedes Dateisystem und für Empfänger-Apps,
 * die den Namen anzeigen.
 */
internal fun sharedImageName(animalId: String, stampMillis: Long): String {
    val safe = animalId.lowercase()
        .replace(Regex("[^a-z0-9_-]"), "_")
        .take(MAX_NAME_PART)
        .ifEmpty { "gruss" }
    return "tierbaby-$safe-$stampMillis.png"
}

private const val MAX_NAME_PART = 40
