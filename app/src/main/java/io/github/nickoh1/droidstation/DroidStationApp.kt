package io.github.nickoh1.droidstation

import android.app.Application
import io.github.nickoh1.droidstation.data.EmulatorSettings
import io.github.nickoh1.droidstation.data.LibraryRepository
import io.github.nickoh1.droidstation.data.db.LibraryDatabase
import io.github.nickoh1.droidstation.data.artwork.ArtworkDownloader
import io.github.nickoh1.droidstation.data.artwork.ArtworkStore
import io.github.nickoh1.droidstation.data.artwork.LibretroThumbnails
import io.github.nickoh1.droidstation.data.artwork.SwitchTitleDb
import io.github.nickoh1.droidstation.launch.GameLauncher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

/**
 * The Application object is created once, before any screen, and lives as
 * long as the app's process. It's a good home for things the whole app
 * shares, like the database. (It's registered in AndroidManifest.xml with
 * android:name.)
 *
 * `by lazy` creates the value the first time someone uses it, not at startup.
 */
class DroidStationApp : Application() {
    /**
     * For work that should outlive any one screen, like downloading
     * artwork. SupervisorJob: one failed task doesn't cancel the others.
     */
    val appScope = CoroutineScope(SupervisorJob())

    private val database by lazy { LibraryDatabase.create(this) }

    val libraryRepository: LibraryRepository by lazy { LibraryRepository(database, contentResolver) }

    val gameLauncher: GameLauncher by lazy { GameLauncher(this) }
    val emulatorSettings: EmulatorSettings by lazy { EmulatorSettings(this) }

    val artworkDownloader: ArtworkDownloader by lazy {
        ArtworkDownloader(
            gameDao = database.gameDao(),
            store = ArtworkStore(this),
            thumbnails = LibretroThumbnails(),
            switchTitleDb = SwitchTitleDb(),
            scope = appScope,
        )
    }
}
