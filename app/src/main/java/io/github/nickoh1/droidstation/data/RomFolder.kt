package io.github.nickoh1.droidstation.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A folder the player picked as a place where ROMs live.
 *
 * [uri] is a "tree URI" from the Storage Access Framework: Android's
 * permission slip that lets us read everything inside that folder, without
 * asking for access to the whole storage.
 */
@Entity(tableName = "rom_folders")
data class RomFolder(
    @PrimaryKey
    val uri: String,
    /** The folder's name, for showing in settings later. */
    val name: String,
)
