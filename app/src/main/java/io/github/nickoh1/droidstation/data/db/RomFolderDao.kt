package io.github.nickoh1.droidstation.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.nickoh1.droidstation.data.RomFolder
import kotlinx.coroutines.flow.Flow

/** Database operations for the ROM folders the player picked. */
@Dao
interface RomFolderDao {
    @Query("SELECT * FROM rom_folders")
    suspend fun getAll(): List<RomFolder>

    /** Every folder, sorted by name, kept up to date for the settings panel. */
    @Query("SELECT * FROM rom_folders ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<RomFolder>>

    /** REPLACE: picking the same folder again just updates its name. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(folder: RomFolder)

    @Query("DELETE FROM rom_folders WHERE uri = :uri")
    suspend fun delete(uri: String)
}
