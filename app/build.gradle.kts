// app/build.gradle.kts (module level)
// Describes how to build the actual Android app: its ID, which Android
// versions it supports, and which libraries it depends on.

plugins {
    alias(libs.plugins.android.application) // "this module is an Android app"
    alias(libs.plugins.kotlin.android)      // "it's written in Kotlin"
    alias(libs.plugins.kotlin.compose)      // "it uses Jetpack Compose for UI"
    alias(libs.plugins.ksp)                 // runs Room's code generator
}

/** The app version: from -PappVersion=1.2.3 if given, else the default here. */
val appVersion: String = (findProperty("appVersion") as String?) ?: "0.1.0"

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

        // versionName is what users see; versionCode is Android's internal
        // number, which must go up with every release so updates install.
        // A release build gets its version from the git tag (v0.2.0 ->
        // -PappVersion=0.2.0, see .github/workflows/release.yml); everything
        // else uses the default below. 0.2.0 becomes code 200, 1.10.3
        // becomes 11003, so the code always goes up with the version.
        versionName = appVersion
        versionCode = appVersion.split(".").map { it.toInt() }.let { (major, minor, patch) ->
            major * 10_000 + minor * 100 + patch
        }
    }

    // The key that signs release APKs. Android only installs signed apps,
    // and only lets an update replace an app signed with the SAME key, so
    // this key must never change or get lost. It's never in the repo: the
    // release workflow puts it in these environment variables from GitHub
    // secrets. Without them, the release APK is built unsigned.
    val keystoreFile = System.getenv("DROIDSTATION_KEYSTORE")
    if (keystoreFile != null) {
        signingConfigs {
            create("release") {
                storeFile = file(keystoreFile)
                storePassword = System.getenv("DROIDSTATION_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("DROIDSTATION_KEY_ALIAS")
                keyPassword = System.getenv("DROIDSTATION_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            if (keystoreFile != null) signingConfig = signingConfigs.getByName("release")
            // Code shrinking (R8) off: it makes the APK smaller but can break
            // code that's looked up by name at runtime, like Room's.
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

// Room writes a JSON description of the database for every version into
// app/schemas. We commit those files: when the database changes later,
// Room compares them to check (and auto-generate) migrations.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose) // lets an Activity show Compose UI

    // ViewModels in Compose: viewModel() and collectAsStateWithLifecycle().
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    // Room database. "ksp" = the compiler plugin that reads our @Entity/@Dao
    // classes and writes the actual SQL code for us at build time.
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx) // coroutine + Flow support
    ksp(libs.androidx.room.compiler)

    // DataStore: remembers settings, like the emulator picked for each system.
    implementation(libs.androidx.datastore.preferences)

    // Coil loads images (downloaded box art) in the background, scales them
    // to the size they're shown at, and keeps recent ones in memory.
    implementation(libs.coil.compose)

    // platform(...) applies the BOM so Compose libs below get matching versions.
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview) // @Preview in Android Studio
    implementation(libs.androidx.compose.material3)          // Material 3 components

    // debugImplementation = only included in debug builds, not the final app.
    debugImplementation(libs.androidx.compose.ui.tooling)

    // testImplementation = only for the unit tests in src/test (run with
    // gradlew test). They run on the computer, not on a device.
    testImplementation(libs.junit)
    // Android's org.json classes are empty stand-ins in unit tests; this is the real thing.
    testImplementation(libs.json)
}
