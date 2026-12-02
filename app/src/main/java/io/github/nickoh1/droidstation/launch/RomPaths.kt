package io.github.nickoh1.droidstation.launch

/**
 * Turns a Storage Access Framework document id into a normal file path.
 *
 * Our ROM URIs look like
 *   content://com.android.externalstorage.documents/tree/.../document/primary%3AROMs%2Fsnes%2FGame.sfc
 * and the last part, decoded, is the "document id": "primary:ROMs/snes/Game.sfc".
 * For the phone's own storage and SD cards that id is just a volume name
 * and a path, so we can rebuild the real path from it:
 *
 *   primary:ROMs/snes/Game.sfc   -> /storage/emulated/0/ROMs/snes/Game.sfc
 *   7233-608C:ROMS/psx/Game.cue  -> /storage/7233-608C/ROMS/psx/Game.cue  (SD card)
 *
 * RetroArch needs this because it only opens plain file paths. Other
 * document providers (cloud drives, USB tools...) have made-up ids, so for
 * those we return null and RetroArch can't be used.
 *
 * This takes plain strings (not android.net.Uri) so the unit tests can run
 * on the computer without an Android device.
 */
object RomPaths {
    const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
    private const val INTERNAL_STORAGE = "/storage/emulated/0"

    /** @param authority the URI's provider, e.g. [EXTERNAL_STORAGE_AUTHORITY]. */
    fun filePath(authority: String?, documentId: String): String? {
        if (authority != EXTERNAL_STORAGE_AUTHORITY) return null
        val volume = documentId.substringBefore(':', missingDelimiterValue = "")
        val path = documentId.substringAfter(':')
        val root = when (volume) {
            "" -> return null
            "primary" -> INTERNAL_STORAGE
            "home" -> "$INTERNAL_STORAGE/Documents" // the "Documents" shortcut in the picker
            else -> "/storage/$volume" // SD cards and USB drives, named by their id
        }
        return if (path.isEmpty()) root else "$root/$path"
    }
}
