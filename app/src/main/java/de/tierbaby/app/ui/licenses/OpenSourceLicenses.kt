package de.tierbaby.app.ui.licenses

import android.content.res.Resources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import de.tierbaby.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream

/**
 * Eine Open-Source-Bibliothek, die in der fertigen App steckt. [modules] sagt, welche
 * Maven-Module der Eintrag abdeckt: eine Gruppe (`androidx.core`), ein Modul
 * (`org.jetbrains:annotations`) oder ein Modul-Präfix mit `*` (`…:kotlinx-coroutines-*`).
 * Ein Test gleicht das mit den tatsächlich ausgelieferten Modulen ab.
 */
@Immutable
data class OssLibrary(
    val name: String,
    val copyright: String,
    val license: String = APACHE_2_0,
    val modules: List<String> = emptyList(),
)

private const val APACHE_2_0 = "Apache License 2.0"
private const val AOSP = "Copyright © The Android Open Source Project"
private const val JETBRAINS = "Copyright © JetBrains s.r.o. und Mitwirkende"
private const val GUAVA = "Copyright © The Guava Authors"
private const val JSPECIFY = "Copyright © The JSpecify Authors"

/**
 * Alle Bibliotheken, die im Release-Build ausgeliefert werden, auch die indirekt
 * mitgelieferten (nur Test-Bibliotheken fehlen). Der Test `LicenseListMatchesReleaseTest`
 * schlägt fehl, sobald ein ausgeliefertes Modul hier fehlt oder ein Eintrag veraltet ist.
 * Alle stehen unter der Apache License 2.0; deren Text liegt in res/raw/apache_license_2_0.txt.
 */
val OPEN_SOURCE_LIBRARIES: List<OssLibrary> = listOf(
    // Kotlin
    OssLibrary(
        "Kotlin Standard Library", JETBRAINS,
        modules = listOf("org.jetbrains.kotlin"),
    ),
    OssLibrary(
        "Kotlin Coroutines (kotlinx.coroutines)", JETBRAINS,
        modules = listOf("org.jetbrains.kotlinx:kotlinx-coroutines-*"),
    ),
    OssLibrary(
        "Kotlin Serialization (kotlinx.serialization)", JETBRAINS,
        modules = listOf("org.jetbrains.kotlinx:kotlinx-serialization-*"),
    ),
    OssLibrary(
        "JetBrains Java Annotations", JETBRAINS,
        modules = listOf("org.jetbrains:annotations"),
    ),
    // Jetpack Compose
    OssLibrary(
        "Jetpack Compose (UI, Foundation, Animation, Runtime)", AOSP,
        modules = listOf("androidx.compose.ui", "androidx.compose.foundation",
            "androidx.compose.animation", "androidx.compose.runtime"),
    ),
    OssLibrary(
        "Compose Material 3", AOSP,
        modules = listOf("androidx.compose.material3"),
    ),
    OssLibrary(
        "Compose Material Ripple", AOSP,
        modules = listOf("androidx.compose.material"),
    ),
    // AndroidX
    OssLibrary(
        "AndroidX Activity", AOSP,
        modules = listOf("androidx.activity"),
    ),
    OssLibrary(
        "AndroidX Annotation", AOSP,
        modules = listOf("androidx.annotation"),
    ),
    OssLibrary(
        "AndroidX Arch Core", AOSP,
        modules = listOf("androidx.arch.core"),
    ),
    OssLibrary(
        "AndroidX Autofill", AOSP,
        modules = listOf("androidx.autofill"),
    ),
    OssLibrary(
        "AndroidX Collection", AOSP,
        modules = listOf("androidx.collection"),
    ),
    OssLibrary(
        "AndroidX Concurrent", AOSP,
        modules = listOf("androidx.concurrent"),
    ),
    OssLibrary(
        "AndroidX Core", AOSP,
        modules = listOf("androidx.core"),
    ),
    OssLibrary(
        "AndroidX CustomView", AOSP,
        modules = listOf("androidx.customview"),
    ),
    OssLibrary(
        "AndroidX Emoji2", AOSP,
        modules = listOf("androidx.emoji2"),
    ),
    OssLibrary(
        "AndroidX Graphics (Path, Shapes)", AOSP,
        modules = listOf("androidx.graphics"),
    ),
    OssLibrary(
        "AndroidX Interpolator", AOSP,
        modules = listOf("androidx.interpolator"),
    ),
    OssLibrary(
        "AndroidX Lifecycle", AOSP,
        modules = listOf("androidx.lifecycle"),
    ),
    OssLibrary(
        "AndroidX NavigationEvent", AOSP,
        modules = listOf("androidx.navigationevent"),
    ),
    OssLibrary(
        "AndroidX ProfileInstaller", AOSP,
        modules = listOf("androidx.profileinstaller"),
    ),
    OssLibrary(
        "AndroidX Room", AOSP,
        modules = listOf("androidx.room"),
    ),
    OssLibrary(
        "AndroidX SavedState", AOSP,
        modules = listOf("androidx.savedstate"),
    ),
    OssLibrary(
        "AndroidX SQLite", AOSP,
        modules = listOf("androidx.sqlite"),
    ),
    OssLibrary(
        "AndroidX Startup", AOSP,
        modules = listOf("androidx.startup"),
    ),
    OssLibrary(
        "AndroidX Tracing", AOSP,
        modules = listOf("androidx.tracing"),
    ),
    OssLibrary(
        "AndroidX VersionedParcelable", AOSP,
        modules = listOf("androidx.versionedparcelable"),
    ),
    OssLibrary(
        "AndroidX Window", AOSP,
        modules = listOf("androidx.window"),
    ),
    OssLibrary(
        "AndroidX WorkManager", AOSP,
        modules = listOf("androidx.work"),
    ),
    // Weitere
    OssLibrary(
        "Guava ListenableFuture", GUAVA,
        modules = listOf("com.google.guava:listenablefuture"),
    ),
    OssLibrary(
        "JSpecify", JSPECIFY,
        modules = listOf("org.jspecify"),
    ),
)

/**
 * Vollbild-Dialog mit allen Open-Source-Bibliotheken und dem Text der Apache License 2.0.
 * Die Apache-Lizenz verlangt, dass die Lizenz mit der App weitergegeben wird.
 */
@Composable
fun OpenSourceLicensesDialog(
    onDismiss: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    secondaryColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val context = LocalContext.current
    val unavailable = stringResource(R.string.licenses_text_unavailable)
    val licenseText by produceState(initialValue = "", context, unavailable) {
        value = withContext(Dispatchers.IO) {
            loadLicenseText(unavailable) {
                context.resources.openRawResource(R.raw.apache_license_2_0)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = containerColor,
            contentColor = contentColor,
        ) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.licenses_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() },
                    )
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.licenses_close), color = accentColor)
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        Text(
                            text = stringResource(R.string.licenses_intro),
                            style = MaterialTheme.typography.bodyMedium,
                            color = secondaryColor,
                        )
                    }
                    items(OPEN_SOURCE_LIBRARIES) { library ->
                        Column {
                            Text(library.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = library.copyright + " · " + library.license,
                                style = MaterialTheme.typography.bodySmall,
                                color = secondaryColor,
                            )
                        }
                    }
                    item { HorizontalDivider(color = secondaryColor.copy(alpha = 0.3f)) }
                    item {
                        Text(
                            text = licenseText,
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryColor,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Liest den Lizenztext und bricht ihn für das Handy um. Fehlt die Datei oder lässt sie sich
 * nicht lesen, kommt [fallback] statt eines Absturzes; der Dialog bleibt benutzbar.
 */
internal fun loadLicenseText(fallback: String, open: () -> InputStream): String =
    try {
        open().bufferedReader().use { it.readText() }.let(::reflowParagraphs)
    } catch (e: IOException) {
        fallback
    } catch (e: Resources.NotFoundException) {
        fallback
    }

/** Die Lizenz ist für 80 Zeichen umbrochen; für das Handy Absätze zu Fließtext zusammenfügen. */
private fun reflowParagraphs(text: String): String =
    text.trim()
        .split(Regex("\\n\\s*\\n"))
        .joinToString("\n\n") { paragraph ->
            paragraph.trim().replace(Regex("\\s+"), " ")
        }
