package io.github.nickoh1.droidstation.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import io.github.nickoh1.droidstation.data.Game
import io.github.nickoh1.droidstation.data.RomFolder

/**
 * The app's database: a single SQLite file on the device that remembers the
 * library between launches, so we don't have to rescan every folder before
 * showing anything.
 *
 * `version` must go up every time a table changes. Room then needs a
 * migration that tells it how to update an existing player's database.
 */
@Database(entities = [Game::class, RomFolder::class], version = 1)
abstract class LibraryDatabase : RoomDatabase() {
    // Room generates the code behind these abstract functions.
    abstract fun gameDao(): GameDao
    abstract fun romFolderDao(): RomFolderDao

    companion object {
        fun create(context: Context): LibraryDatabase =
            Room.databaseBuilder(context, LibraryDatabase::class.java, "library.db").build()
    }
}
