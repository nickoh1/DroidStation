package io.github.nickoh1.droidstation.data.scan

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import io.github.nickoh1.droidstation.data.Platform

/** A game file the scanner found. */
data class ScannedRom(
    val uri: String,
    val fileName: String,
    val title: String,
    val platform: Platform,
)

/**
 * Walks through a ROM folder (and all of its subfolders) and finds the games.
 *
 * The folder comes from the Storage Access Framework (SAF), so we can't use
 * java.io.File. Instead we ask the folder's "documents provider" for lists of
 * children with ContentResolver queries, like asking a small database.
 * DocumentsContract builds the URIs for those queries.
 *
 * All of this is slow disk work: only call [scan] from a background thread.
 */
class RomScanner(private val resolver: ContentResolver) {

    /**
     * Returns every game in [treeUri], or null if the folder can't be read
     * right now (deleted, or on an SD card that was taken out). Callers must
     * treat null differently from "an empty list", or a missing SD card would
     * wipe those games from the library.
     */
    fun scan(treeUri: Uri): List<ScannedRom>? {
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)
        val found = mutableListOf<ScannedRom>()

        // Folders still to visit. Instead of a recursive function we keep a
        // to-do list (a "stack"), so very deep folder trees can't overflow.
        val toVisit = ArrayDeque<FolderToVisit>()
        toVisit.addLast(FolderToVisit(rootId, platformHint = null, depth = 0))

        while (toVisit.isNotEmpty()) {
            val folder = toVisit.removeLast()
            val children = listChildren(treeUri, folder.documentId)
                ?: if (folder.depth == 0) return null else continue

            for (child in children) {
                if (child.isDirectory && folder.depth < MAX_DEPTH && !Platform.isUnsupportedSystemFolder(child.name)) {
                    // A subfolder named after a system ("psx") sets the
                    // platform for everything inside it. Otherwise it
                    // inherits the hint of the folder it's in.
                    val hint = Platform.fromFolderName(child.name) ?: folder.platformHint
                    toVisit.addLast(FolderToVisit(child.documentId, hint, folder.depth + 1))
                }
            }
            found += gamesInFolder(treeUri, children.filterNot { it.isDirectory }, folder.platformHint)
        }
        return found
    }

    /** Picks out the games among the files of one folder. */
    private fun gamesInFolder(treeUri: Uri, files: List<Child>, platformHint: Platform?): List<ScannedRom> {
        // Disc games are often several files: "Game.cue" lists its tracks
        // ("Game (Track 1).bin", ...) and "Game.m3u" lists its discs. Only
        // the list file is the game, so collect the names it points to and
        // skip those files.
        val partFiles = files
            .filter { it.extension in PLAYLIST_EXTENSIONS && it.size in 1..MAX_PLAYLIST_BYTES }
            .flatMap { referencedFileNames(treeUri, it) }
            .toSet()

        return files.mapNotNull { file ->
            if (file.name.lowercase() in partFiles) return@mapNotNull null
            val platform = detectPlatform(file.extension, platformHint) ?: return@mapNotNull null
            // Switch updates and DLC aren't games you can start on their own.
            if (platform == Platform.SWITCH && isSwitchAddOn(file.name)) return@mapNotNull null
            ScannedRom(
                uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, file.documentId).toString(),
                fileName = file.name,
                title = titleFromFileName(file.name),
                platform = platform,
            )
        }
    }

    /** Lists a folder's children, or returns null if the folder can't be read. */
    private fun listChildren(treeUri: Uri, documentId: String): List<Child>? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId)
        val columns = arrayOf(
            Document.COLUMN_DOCUMENT_ID,
            Document.COLUMN_DISPLAY_NAME,
            Document.COLUMN_MIME_TYPE,
            Document.COLUMN_SIZE,
        )
        return try {
            // `use` closes the cursor when we're done, even if something throws.
            resolver.query(childrenUri, columns, null, null, null)?.use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val name = cursor.getString(1) ?: continue
                        // Skip hidden files and folders like ".thumbnails".
                        if (name.startsWith(".")) continue
                        add(
                            Child(
                                documentId = cursor.getString(0),
                                name = name,
                                isDirectory = cursor.getString(2) == Document.MIME_TYPE_DIR,
                                size = if (cursor.isNull(3)) 0L else cursor.getLong(3),
                            ),
                        )
                    }
                }
            }
        } catch (e: Exception) {
            // The provider throws if the folder vanished or we lost permission.
            null
        }
    }

    /** Reads a .cue or .m3u file and returns the (lowercase) names of the files it lists. */
    private fun referencedFileNames(treeUri: Uri, playlist: Child): List<String> {
        val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, playlist.documentId)
        val lines = try {
            resolver.openInputStream(uri)?.bufferedReader()?.use { it.readLines() }
        } catch (e: Exception) {
            null
        } ?: return emptyList()

        return lines.mapNotNull { rawLine ->
            val line = rawLine.trim()
            val path = when (playlist.extension) {
                // A cue line looks like:  FILE "Game (Track 1).bin" BINARY
                "cue" -> CUE_FILE_LINE.find(line)?.let { it.groupValues[1].ifEmpty { it.groupValues[2] } }
                // An m3u line is a file path; lines starting with # are comments.
                else -> line.takeUnless { it.isEmpty() || it.startsWith("#") }
            }
            // Keep only the name: the files usually sit next to the playlist.
            path?.substringAfterLast('/')?.substringAfterLast('\\')?.lowercase()
        }
    }

    private data class FolderToVisit(val documentId: String, val platformHint: Platform?, val depth: Int)

    private data class Child(val documentId: String, val name: String, val isDirectory: Boolean, val size: Long) {
        val extension: String get() = name.substringAfterLast('.', "").lowercase()
    }

    companion object {
        /** Stop going deeper than this, in case of a huge or looping folder tree. */
        private const val MAX_DEPTH = 8
        private val PLAYLIST_EXTENSIONS = setOf("cue", "m3u")
        /** Real cue/m3u files are tiny; anything big is something else. */
        private const val MAX_PLAYLIST_BYTES = 64L * 1024

        /** Matches FILE "name" TYPE, or FILE name TYPE without quotes. */
        private val CUE_FILE_LINE = Regex("""^FILE\s+(?:"([^"]+)"|(\S+))""", RegexOption.IGNORE_CASE)

        /** Matches tags like "(USA)", "(Disc 1)" or "[!]" in file names. */
        private val TAGS = Regex("""\s*[(\[][^)\]]*[)\]]""")

        /**
         * Folder hint first, then the extension (see [Platform] for the rules).
         * The fallback also catches mixed folders, like .gbc games kept in "gb".
         */
        fun detectPlatform(extension: String, platformHint: Platform?): Platform? =
            platformHint?.takeIf { extension in it.extensions }
                ?: Platform.fromExtension(extension)

        /** A 16-digit hex Switch title id in brackets, e.g. "[0100ABC001234000]". */
        private val SWITCH_TITLE_ID = Regex("""\[([0-9a-fA-F]{16})]""")

        /** Tags dump tools put on update and DLC files. */
        private val SWITCH_ADD_ON_TAG = Regex("""[(\[](upd|update|dlc)[)\]]""", RegexOption.IGNORE_CASE)

        /**
         * True for a Switch update or DLC file, like "Game [0100ABC001234800][v65536].nsp".
         *
         * Every Switch title has an id, and dump tools usually put it in the
         * file name. A base game's id ends in "000", an update's in "800",
         * and a DLC's in its own number ("001", "002"...). So any id that
         * doesn't end in "000" is an add-on. Files with no id are kept,
         * unless they're tagged [UPD] or [DLC].
         */
        fun isSwitchAddOn(fileName: String): Boolean {
            val titleId = SWITCH_TITLE_ID.find(fileName)?.groupValues?.get(1)
            if (titleId != null) return !titleId.endsWith("000")
            return SWITCH_ADD_ON_TAG.containsMatchIn(fileName)
        }

        /** "Neon Drift (USA) [!].cue" -> "Neon Drift". */
        fun titleFromFileName(fileName: String): String {
            val baseName = fileName.substringBeforeLast('.')
            val cleaned = baseName
                .replace(TAGS, "")
                .replace('_', ' ')
                .replace(Regex("""\s+"""), " ")
                .trim()
            return cleaned.ifEmpty { baseName }
        }
    }
}
