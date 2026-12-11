import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

/** Lädt eine optionale .properties-Datei aus dem Projektordner (fehlt sie, bleibt die Liste leer). */
fun props(name: String) = Properties().apply {
    val f = rootProject.file(name)
    if (f.exists()) f.inputStream().use { load(it) }
}

// Private Angaben (App-Kennung, Name, Schlüssel) stehen nur in private-flavor.properties.
// Die Datei ist per .gitignore ausgeschlossen und nicht Teil des öffentlichen Quellcodes.
val privat = props("private-flavor.properties")
// Signaturdaten der öffentlichen Ausgabe (ebenfalls nicht im Repository).
val github = props("github-signing.properties")

android {
    namespace = "app.pdfextractor"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    defaultConfig {
        minSdk = 29
        targetSdk = 35
        versionCode = 2
        versionName = "2.0"
    }

    signingConfigs {
        if (privat.getProperty("storeFile") != null) create("privat") {
            storeFile = rootProject.file(privat.getProperty("storeFile"))
            storePassword = privat.getProperty("storePassword")
            keyAlias = privat.getProperty("keyAlias")
            keyPassword = privat.getProperty("keyPassword")
        }
        if (github.getProperty("storeFile") != null) create("github") {
            storeFile = rootProject.file(github.getProperty("storeFile"))
            storePassword = github.getProperty("storePassword")
            keyAlias = github.getProperty("keyAlias")
            keyPassword = github.getProperty("keyPassword")
        }
    }

    flavorDimensions += "edition"
    productFlavors {
        create("privat") {
            dimension = "edition"
            applicationId = privat.getProperty("applicationId", "app.pdfextractor.privat")
            resValue("string", "app_name", privat.getProperty("appName", "PDF Extractor (private)"))
            buildConfigField("String", "DEFAULT_LANG", "\"de\"")
            buildConfigField("boolean", "FIRST_RUN_LANGUAGE_PICKER", "false")
            signingConfigs.findByName("privat")?.let { signingConfig = it }
        }
        create("github") {
            dimension = "edition"
            applicationId = "app.pdfextractor"
            resValue("string", "app_name", "PDF Extractor")
            buildConfigField("String", "DEFAULT_LANG", "\"en\"")
            buildConfigField("boolean", "FIRST_RUN_LANGUAGE_PICKER", "true")
            signingConfigs.findByName("github")?.let { signingConfig = it }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "META-INF/DEPENDENCIES", "META-INF/LICENSE*", "META-INF/NOTICE*")
        }
    }

    lint {
        disable += setOf("MissingTranslation")
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
        // Robolectric lädt das Android-Abbild zur Laufzeit; Google-Spiegel wie in settings.gradle.kts
        unitTests.all { it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2") }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")

    testImplementation("junit:junit:4.13.2")
    // Oberflächentests (laufen auf dem PC, ohne Gerät)
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
}
