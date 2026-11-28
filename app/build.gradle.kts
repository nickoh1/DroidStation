// app/build.gradle.kts (module level)
// Describes how to build the actual Android app: its ID, which Android
// versions it supports, and which libraries it depends on.

plugins {
    alias(libs.plugins.android.application) // "this module is an Android app"
    alias(libs.plugins.kotlin.android)      // "it's written in Kotlin"
    alias(libs.plugins.kotlin.compose)      // "it uses Jetpack Compose for UI"
}

android {
    // The package that holds our Kotlin code + generated R class.
    namespace = "io.github.nickoh1.droidstation"

    // compileSdk = the newest Android API we compile against (Android 15).
    compileSdk = 35

    defaultConfig {
        // applicationId = the app's unique ID on a device / Play Store.
        // Using io.github.<username> is a convention for open-source projects.
        applicationId = "io.github.nickoh1.droidstation"

        // minSdk 26 = Android 8.0. Same minimum as RetroHRAI, and covers
        // basically every retro handheld (Retroid, AYN Odin, Anbernic...).
        minSdk = 26
        targetSdk = 35

        versionCode = 1        // internal number, must go up with every release
        versionName = "0.1.0"  // what users see
    }

    buildTypes {
        release {
            // Code shrinking off for now; we'll turn it on when we make releases.
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
        compose = true // turn on Jetpack Compose
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose) // lets an Activity show Compose UI

    // platform(...) applies the BOM so Compose libs below get matching versions.
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview) // @Preview in Android Studio
    implementation(libs.androidx.compose.material3)          // Material 3 components

    // debugImplementation = only included in debug builds, not the final app.
    debugImplementation(libs.androidx.compose.ui.tooling)
}
