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
}
