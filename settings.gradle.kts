// settings.gradle.kts
// The FIRST file Gradle (Android's build tool) reads. It answers two questions:
//   1. Where should Gradle download plugins and libraries from?
//   2. Which "modules" (sub-projects) make up this project?

pluginManagement {
    // Plugins are tools that teach Gradle how to build things (e.g. Android apps).
    repositories {
        google()            // Google's repo: Android Gradle Plugin, Jetpack libraries
        mavenCentral()      // The main public Java/Kotlin library repo
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    // FAIL_ON_PROJECT_REPOS = every module must use the repos listed here.
    // This keeps the whole project consistent.
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "DroidStation"

// For now we only have one module: the app itself.
// Later we could split code into modules like ":core:data" to show off architecture.
include(":app")
