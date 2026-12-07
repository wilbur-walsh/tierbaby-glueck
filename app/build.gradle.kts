import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "de.tierbaby.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "de.tierbaby.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 9
        versionName = "9.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
            // Zum Teilen mit Freunden mit dem Debug-Schlüssel signiert
            signingConfig = signingConfigs.getByName("debug")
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
    androidTestImplementation(libs.androidx.work.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
