import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// The version is set by hand in defaultConfig, as plain literals (F-Droid reads them from
// this file): versionName "major.minor.patch" and versionCode = major * 10000 + minor * 100
// + patch (0.3.0 -> 300). The commit id says exactly what code a build is.

fun git(vararg args: String): String? = try {
    providers.exec {
        commandLine("git", *args)
        isIgnoreExitValue = true
    }.standardOutput.asText.get().trim().takeIf { it.isNotEmpty() }
} catch (e: Exception) {
    null
}

val gitCommit = (git("rev-parse", "--short", "HEAD") ?: "unknown") +
    if (git("status", "--porcelain") != null) "-dirty" else ""

// The release signing key lives in signing/ (git-ignored, never committed). Without it
// (CI, F-Droid, other machines) the release APK is built unsigned; F-Droid signs its own.
val signingProps = rootProject.file("signing/keystore.properties").takeIf { it.exists() }?.let { f ->
    Properties().apply { f.inputStream().use { load(it) } }
}

android {
    namespace = "com.simpleser.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.simpleser.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 400
        versionName = "0.4.0"
        buildConfigField("String", "GIT_COMMIT", "\"$gitCommit\"")
    }

    signingConfigs {
        if (signingProps != null) {
            create("release") {
                storeFile = rootProject.file("signing/" + signingProps.getProperty("storeFile"))
                storePassword = signingProps.getProperty("storePassword")
                keyAlias = signingProps.getProperty("keyAlias")
                keyPassword = signingProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            // R8 drops the code and resources the app never uses (most of the libraries,
            // and all but a few Material icons): about 19 MB down to a few.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.guava)

    // ExoPlayer + MediaSessionService: background playback, lock screen and headset controls.
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)

    // Deletes old downloads in the background (CleanupWorker).
    implementation(libs.androidx.work.runtime)

    testImplementation(libs.junit)
    // Real XmlPullParser for JVM unit tests (android.jar only has stubs).
    testImplementation(libs.kxml2)
    // Real org.json for FeedCacheTest (android.jar only has stubs).
    testImplementation(libs.org.json)
}
