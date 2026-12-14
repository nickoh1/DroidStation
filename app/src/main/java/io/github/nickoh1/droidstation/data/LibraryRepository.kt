package io.github.nickoh1.droidstation.data

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.room.withTransaction
import io.github.nickoh1.droidstation.data.db.LibraryDatabase
import io.github.nickoh1.droidstation.data.scan.RomScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The one place the rest of the app goes to for the game library.
 *
 * A "repository" hides where data comes from. The UI just asks for the
 * games and doesn't care that they live in Room and are filled in by
 * scanning folders.
 */
class LibraryRepository(
    private val database: LibraryDatabase,
    private val resolver: ContentResolver,
) {
    private val gameDao = database.gameDao()
    private val folderDao = database.romFolderDao()
    private val scanner = RomScanner(resolver)

    /** Only one scan at a time: a Mutex makes a second caller wait its turn. */
    private val scanLock = Mutex()

    /** All games, kept up to date by the database. */
    val games: Flow<List<Game>> = gameDao.observeAll()

    /** The ROM folders the player picked, for the settings panel. */
    val folders: Flow<List<RomFolder>> = folderDao.observeAll()

    /** How many games have no box art yet. */
    val gamesWithoutCoverCount: Flow<Int> = gameDao.observeWithoutCoverCount()

    /** Adds [game] to the favorites, or takes it out again. */
    suspend fun setFavorite(game: Game, favorite: Boolean) = gameDao.setFavorite(game.id, favorite)

    /** Notes that [game] was just started, which moves it to the front of the Recent tab. */
    suspend fun markPlayed(game: Game) = gameDao.setLastPlayed(game.id, System.currentTimeMillis())

    /**
     * Remembers a folder the player picked in the system folder picker and
     * scans it.
     */
    suspend fun addFolder(treeUri: Uri) {
        // The picker's permission normally ends when the app closes. Taking a
        // "persistable" permission keeps it across restarts and reboots.
        resolver.takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)

        val folder = RomFolder(uri = treeUri.toString(), name = folderName(treeUri))
        folderDao.insert(folder)
        scanLock.withLock { scanFolder(folder) }
    }

    /**
     * Forgets [folder] and its games (with their favorites and play dates),
     * and gives back our access to it. The files themselves aren't touched.
     * Their box art is deleted with the next artwork download.
     */
    suspend fun removeFolder(folder: RomFolder) = scanLock.withLock {
        database.withTransaction {
            gameDao.deleteInFolder(folder.uri)
            folderDao.delete(folder.uri)
        }
        // runCatching: if Android already took the access away, there's nothing to give back.
        runCatching {
            resolver.releasePersistableUriPermission(Uri.parse(folder.uri), Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /** Scans every saved folder again, picking up added and deleted games. */
    suspend fun rescanAll() = scanLock.withLock {
        for (folder in folderDao.getAll()) {
            if (hasPermission(folder.uri)) {
                scanFolder(folder)
            } else {
                // The player (or Android) took our access away: forget the folder.
                database.withTransaction {
                    gameDao.deleteInFolder(folder.uri)
                    folderDao.delete(folder.uri)
                }
            }
        }
    }

    /** Brings the games table in line with what's in [folder] right now. */
    private suspend fun scanFolder(folder: RomFolder) {
        // Dispatchers.IO = a pool of threads meant for slow disk/network work.
        val scanned = withContext(Dispatchers.IO) { scanner.scan(Uri.parse(folder.uri)) }
            ?: return // Folder unreadable (e.g. SD card out): keep its games for now.

        // A transaction makes all these changes happen at once: the UI never
        // sees a half-updated library, and a crash midway changes nothing.
        database.withTransaction {
            val known = gameDao.urisInFolder(folder.uri).toSet()
            val onDisk = scanned.map { it.uri }.toSet()

            // Games whose files are gone.
            (known - onDisk).forEach { gameDao.deleteByUri(it) }

            // New files. Games we already know keep their row and id.
            gameDao.insertAll(
                scanned
                    .filter { it.uri !in known }
                    .map { rom ->
                        Game(
                            title = rom.title,
                            platform = rom.platform,
                            uri = rom.uri,
                            fileName = rom.fileName,
                            folderUri = folder.uri,
                        )
                    },
            )
        }
    }

    private fun hasPermission(uri: String): Boolean =
        resolver.persistedUriPermissions.any { it.uri.toString() == uri && it.isReadPermission }

    /** Asks the provider for the folder's display name, e.g. "ROMs". */
    private suspend fun folderName(treeUri: Uri): String = withContext(Dispatchers.IO) {
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootId)
        runCatching {
            resolver.query(rootUri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        }.getOrNull() ?: rootId.substringAfterLast(':').substringAfterLast('/')
    }
}
