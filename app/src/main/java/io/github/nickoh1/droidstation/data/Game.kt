package io.github.nickoh1.droidstation.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One game in the library, and also one row in the "games" database table.
 *
 * A `data class` is a class whose job is to hold values. Kotlin writes
 * equals(), hashCode(), toString() and copy() for it automatically.
 *
 * @Entity tells Room to make a table from this class: every property becomes
 * a column. The unique index on [uri] means the same file can never be
 * added twice, and makes looking a game up by its file fast.
 */
@Entity(
    tableName = "games",
    indices = [Index(value = ["uri"], unique = true), Index(value = ["folderUri"])],
)
data class Game(
    /** 0 means "not saved yet": Room then picks the next free number. */
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val platform: Platform,
    /** The ROM file, as a content:// URI from the Storage Access Framework. */
    val uri: String,
    /** The file name, e.g. "Neon Drift (USA).cue". */
    val fileName: String,
    /** The ROM folder this game was found in (see [RomFolder]). */
    val folderUri: String,
    // Not filled in yet: the sample games in previews use them.
    val year: Int? = null,
    val description: String? = null,
    /** Box art, as a file in the app's private storage (see artwork/ArtworkDownloader). Null = none yet. */
    val coverPath: String? = null,
    /** A screenshot or title screen for the home screen background, also a file. */
    val backgroundPath: String? = null,
    /**
     * Marked as a favorite by the player (X on the home screen).
     * defaultValue tells SQLite what to put in this column for games that
     * were already in the database before the column existed: "0" = false.
     */
    @ColumnInfo(defaultValue = "0")
    val isFavorite: Boolean = false,
    /**
     * When the game was last started, in milliseconds since 1970 (what
     * System.currentTimeMillis() gives). Null = never played from DroidStation.
     */
    val lastPlayedAt: Long? = null,
)
