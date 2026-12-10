package io.github.nickoh1.droidstation.data.db

import android.content.Context
import androidx.room.AutoMigration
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
 *
 * Version history:
 *  1. Games and ROM folders.
 *  2. Artwork columns (coverPath, backgroundPath).
 *  3. Favorites (isFavorite).
 *  4. Recently played (lastPlayedAt).
 *
 * An AutoMigration works out the changes by itself, by comparing the
 * schema files in app/schemas (1.json, 2.json...). That works when columns
 * are only added. Renaming or deleting one needs a hand-written migration.
 */
@Database(
    entities = [Game::class, RomFolder::class],
    version = 4,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
    ],
)
abstract class LibraryDatabase : RoomDatabase() {
    // Room generates the code behind these abstract functions.
    abstract fun gameDao(): GameDao
    abstract fun romFolderDao(): RomFolderDao

    companion object {
        fun create(context: Context): LibraryDatabase =
            Room.databaseBuilder(context, LibraryDatabase::class.java, "library.db").build()
    }
}
