package io.github.nickoh1.droidstation.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.nickoh1.droidstation.data.Game
import kotlinx.coroutines.flow.Flow

/**
 * DAO = "Data Access Object": the list of database operations for games.
 *
 * We only write the SQL (or nothing at all, for @Insert). Room checks the
 * SQL while building the app and generates the code that runs it, so a
 * typo in a column name is a build error, not a crash on the player's device.
 *
 * `suspend` functions run on a background thread for us, so the database
 * never freezes the UI.
 */
@Dao
interface GameDao {
    /**
     * Every game, sorted by title. A Flow is a stream of values: Room sends
     * a fresh list every time the games table changes, so the home screen
     * updates by itself after a scan.
     */
    @Query("SELECT * FROM games ORDER BY title COLLATE NOCASE, platform")
    fun observeAll(): Flow<List<Game>>

    @Query("SELECT uri FROM games WHERE folderUri = :folderUri")
    suspend fun urisInFolder(folderUri: String): List<String>

    /** IGNORE: if a game with the same uri already exists, keep the old row (and its id). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(games: List<Game>)

    @Query("DELETE FROM games WHERE uri = :uri")
    suspend fun deleteByUri(uri: String)

    @Query("DELETE FROM games WHERE folderUri = :folderUri")
    suspend fun deleteInFolder(folderUri: String)

    /** Games with no box art yet, in the order they're shown. */
    @Query("SELECT * FROM games WHERE coverPath IS NULL ORDER BY title COLLATE NOCASE, platform")
    suspend fun gamesWithoutCover(): List<Game>

    /** How many games have no box art, kept up to date like [observeAll]. */
    @Query("SELECT COUNT(*) FROM games WHERE coverPath IS NULL")
    fun observeWithoutCoverCount(): Flow<Int>

    /** Every artwork file a game still points to. UNION joins both columns into one list. */
    @Query(
        "SELECT coverPath FROM games WHERE coverPath IS NOT NULL " +
            "UNION SELECT backgroundPath FROM games WHERE backgroundPath IS NOT NULL",
    )
    suspend fun artworkPaths(): List<String>

    /** Saves a game's artwork files. If the game was removed meanwhile (by a rescan), nothing happens. */
    @Query("UPDATE games SET coverPath = :coverPath, backgroundPath = :backgroundPath WHERE id = :id")
    suspend fun setArtwork(id: Long, coverPath: String?, backgroundPath: String?)

    /** Marks a game as a favorite, or not. A rescan keeps this, because known games keep their row. */
    @Query("UPDATE games SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    /** Remembers when a game was last started, for the Recent tab. */
    @Query("UPDATE games SET lastPlayedAt = :time WHERE id = :id")
    suspend fun setLastPlayed(id: Long, time: Long)
}
