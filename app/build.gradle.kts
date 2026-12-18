import java.util.Properties
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.artifacts.result.ResolvedDependencyResult
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.baselineprofile)
}

// Release-Schlüssel aus keystore.properties (nicht im Repo). Fehlt die Datei, bleibt der
// Release-Build unsigniert, er wird nie mit dem Debug-Schlüssel signiert.
val keystoreProperties = rootProject.file("keystore.properties")
    .takeIf { it.exists() }
    ?.let { file -> Properties().apply { file.inputStream().use(::load) } }

android {
    namespace = "de.tierbaby.app"
    // Die aktuellen Compose-Bibliotheken verlangen mindestens Android 37.1 zum Kompilieren
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "de.lazyjoe.tierbaby"
        minSdk = 26
        targetSdk = 36
        versionCode = 13
        versionName = "13.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystoreProperties != null) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8 (ab AGP 8 im Full Mode): kleinere APK, schnellerer Start
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }

    testOptions {
        // android.util.Log & Co. liefern in JVM-Unit-Tests Standardwerte statt Fehler
        unitTests.isReturnDefaultValues = true
    }

    lint {
        // Android Lint bricht den Build bei Fehlern ab (z. B. fehlende Berechtigungsprüfung)
        abortOnError = true
        checkReleaseBuilds = true
    }
}

baselineProfile {
    // Profile nur auf Wunsch neu erzeugen (Generate Baseline Profile), nicht bei jedem Build
    automaticGenerationDuringBuild = false
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

// APK-Namen: TierbabyGlueck-release.apk und TierbabyGlueck-debug.apk statt app-….apk
base {
    archivesName.set("TierbabyGlueck")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.core.ktx)
    // Tägliche Nachricht: akkuschonend gebündelt statt exakter Wecker
    implementation(libs.androidx.work.runtime.ktx)
    // Installiert Baseline-Profile (eigene und die von Compose) → schnellerer Kaltstart
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":benchmark"))

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    // Fängt das Teilen-Menü im Test ab: Es öffnet sich nicht wirklich, nichts wird verschickt
    androidTestImplementation(libs.androidx.test.espresso.intents)
    androidTestImplementation(libs.androidx.work.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

/**
 * Schreibt alle Maven-Module, die im Release-Build ausgeliefert werden (ohne BOMs), in eine
 * Datei. Der Unit-Test LicenseListMatchesReleaseTest gleicht sie mit der Lizenzliste ab.
 */
abstract class WriteReleaseModules : DefaultTask() {
    @get:Input
    abstract val graph: Property<ResolvedComponentResult>

    @get:OutputFile
    abstract val output: RegularFileProperty

    @TaskAction
    fun write() {
        val modules = sortedSetOf<String>()
        val seen = HashSet<ResolvedComponentResult>()
        val queue = ArrayDeque(listOf(graph.get()))
        while (queue.isNotEmpty()) {
            val component = queue.removeFirst()
            if (!seen.add(component)) continue
            (component.id as? ModuleComponentIdentifier)
                ?.takeUnless { it.module.endsWith("-bom") }
                ?.let { modules += "${it.group}:${it.module}" }
            component.dependencies.filterIsInstance<ResolvedDependencyResult>()
                .forEach { queue += it.selected }
        }
        output.get().asFile.writeText(modules.joinToString("\n"))
    }
}

val releaseModules = tasks.register<WriteReleaseModules>("writeReleaseModules") {
    graph.set(
        configurations.named("releaseRuntimeClasspath")
            .flatMap { it.incoming.resolutionResult.rootComponent },
    )
    output.set(layout.buildDirectory.file("generated/oss/release-modules.txt"))
}

tasks.withType<Test>().configureEach {
    val modulesFile = releaseModules.flatMap { it.output }
    inputs.file(modulesFile)
    systemProperty("oss.releaseModules", modulesFile.get().asFile.absolutePath)
}
