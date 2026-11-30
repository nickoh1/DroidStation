package io.github.nickoh1.droidstation

import android.app.Application
import io.github.nickoh1.droidstation.data.LibraryRepository
import io.github.nickoh1.droidstation.data.db.LibraryDatabase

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
}
