package io.github.nickoh1.droidstation

import android.app.Application
import io.github.nickoh1.droidstation.data.EmulatorSettings
import io.github.nickoh1.droidstation.data.LibraryRepository
import io.github.nickoh1.droidstation.data.db.LibraryDatabase
import io.github.nickoh1.droidstation.launch.GameLauncher

/**
 * The Application object is created once, before any screen, and lives as
 * long as the app's process. It's a good home for things the whole app
 * shares, like the database. (It's registered in AndroidManifest.xml with
 * android:name.)
 *
 * `by lazy` creates the value the first time someone uses it, not at startup.
 */
class DroidStationApp : Application() {
    val libraryRepository: LibraryRepository by lazy {
        LibraryRepository(LibraryDatabase.create(this), contentResolver)
    }

    val gameLauncher: GameLauncher by lazy { GameLauncher(this) }
    val emulatorSettings: EmulatorSettings by lazy { EmulatorSettings(this) }
}
