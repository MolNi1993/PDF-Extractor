pluginManagement {
    repositories {
        google()
        // Google-Spiegel von Maven Central: zuverlässiger bei großen Dateien (z. B. Robolectric)
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Google-Spiegel von Maven Central: zuverlässiger bei großen Dateien (z. B. Robolectric)
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        mavenCentral()
    }
}
rootProject.name = "PdfExtractor"
include(":app")
