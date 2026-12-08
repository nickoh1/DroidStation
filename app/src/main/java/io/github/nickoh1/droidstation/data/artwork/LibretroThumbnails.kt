package io.github.nickoh1.droidstation.data.artwork

import io.github.nickoh1.droidstation.data.Platform
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder

/**
 * Box art and screenshots from libretro-thumbnails, the free picture
 * collection RetroArch uses. No account or key is needed.
 *
 * Each system is a GitHub repository (github.com/libretro-thumbnails) with
 * three folders of PNG files, named after the game's standard name
 * ("Crash Bandicoot (USA).png"):
 *
 *   Named_Boxarts/  box covers       -> our tiles
 *   Named_Snaps/    in-game pictures -> the home screen background
 *   Named_Titles/   title screens    -> the background, if there's no snap
 *
 * Finding a game's picture:
 *  1. Download the list of box art names for the system (once per download
 *     run), using GitHub's API.
 *  2. Pick the name that matches the ROM file (see [ThumbnailMatcher]).
 *  3. Download that name from each folder.
 *
 * GitHub allows 60 API requests an hour without an account, and the list
 * takes 2, so that's plenty for one run. If the limit is reached anyway,
 * only the ROM's exact file name is tried (step 2 is skipped).
 */
class LibretroThumbnails {

    /** One file or folder in a GitHub tree listing. */
    internal data class TreeEntry(val path: String, val sha: String)

    /** Thrown when GitHub refuses to list files, e.g. after 60 requests in an hour. */
    class ListingUnavailable : Exception()

    /**
     * Every box art name for the system in [repo], without ".png".
     *
     * @throws ListingUnavailable if GitHub refused.
     * @throws IOException if there's no connection.
     */
    @Throws(IOException::class, ListingUnavailable::class)
    fun boxArtNames(repo: String): List<String> {
        // A repository is a tree of folders. First get the top folder, to find
        // Named_Boxarts' id ("sha"), then list just that folder. Listing the
        // whole repository at once is too big for GitHub's API.
        val root = apiTree("$API_URL/$repo/git/trees/$BRANCH")
        val folderSha = treeEntries(root).firstOrNull { it.path == BOX_ARTS }?.sha
            ?: throw ListingUnavailable()
        return treeEntries(apiTree("$API_URL/$repo/git/trees/$folderSha"))
            .map { it.path }
            .filter { it.endsWith(".png") }
            .map { it.removeSuffix(".png") }
    }

    /**
     * Downloads [name] from [folder], or returns null if it doesn't exist.
     *
     * Some files are git "links" to another file (e.g. disc 2's cover points
     * to disc 1's). Downloaded directly, a link is just a short text with the
     * other file's name, so we follow it.
     *
     * @throws IOException if there's no connection.
     */
    @Throws(IOException::class)
    fun download(repo: String, folder: String, name: String): ByteArray? {
        var path = "$folder/$name.png"
        repeat(MAX_LINKS + 1) {
            val response = httpGet("$RAW_URL/$repo/$BRANCH/${encodePath(path)}")
            if (response.code != 200) return null
            val target = linkTarget(response.body) ?: return response.body
            path = resolveLink(path, target)
        }
        return null // a chain of links that never ends
    }

    private fun apiTree(url: String): JSONObject {
        val response = httpGet(url)
        // 403/429 = rate limit reached; anything else unexpected counts the same.
        if (response.code != 200) throw ListingUnavailable()
        return try {
            JSONObject(response.text)
        } catch (e: Exception) {
            throw ListingUnavailable()
        }
    }

    companion object {
        const val BOX_ARTS = "Named_Boxarts"
        const val SNAPS = "Named_Snaps"
        const val TITLES = "Named_Titles"

        private const val API_URL = "https://api.github.com/repos/libretro-thumbnails"
        private const val RAW_URL = "https://raw.githubusercontent.com/libretro-thumbnails"
        private const val BRANCH = "master"
        private const val MAX_LINKS = 3

        /**
         * Reads GitHub's tree listing:
         *
         * { "sha": "...", "tree": [
         *     { "path": "Crash Bandicoot (USA).png", "mode": "100644", "type": "blob", "sha": "..." },
         *     ...
         * ], "truncated": false }
         */
        internal fun treeEntries(json: JSONObject): List<TreeEntry> {
            val tree = json.optJSONArray("tree") ?: return emptyList()
            return (0 until tree.length()).mapNotNull { index ->
                val entry = tree.optJSONObject(index) ?: return@mapNotNull null
                val path = entry.optString("path").ifEmpty { return@mapNotNull null }
                TreeEntry(path, entry.optString("sha"))
            }
        }

        /**
         * If [body] is a link rather than a picture, the file name it points
         * to; otherwise null. Every PNG starts with the same 4 bytes, and a
         * link is a short line of text.
         */
        internal fun linkTarget(body: ByteArray): String? {
            val isPng = body.size >= 4 && body[0] == 0x89.toByte() && body[1] == 'P'.code.toByte() &&
                body[2] == 'N'.code.toByte() && body[3] == 'G'.code.toByte()
            if (isPng || body.isEmpty() || body.size > 1024) return null
            return body.toString(Charsets.UTF_8).trim().takeIf { it.endsWith(".png") }
        }

        /**
         * A link's target is relative to the link's own folder:
         * "Named_Boxarts/Game (Disc 2).png" + "Game (Disc 1).png" -> "Named_Boxarts/Game (Disc 1).png".
         * "../" steps up one folder.
         */
        internal fun resolveLink(linkPath: String, target: String): String {
            val parts = linkPath.split('/').dropLast(1).toMutableList()
            for (part in target.split('/')) {
                when (part) {
                    ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                    ".", "" -> {}
                    else -> parts += part
                }
            }
            return parts.joinToString("/")
        }

        /** URL-encodes each folder name and the file name, keeping the slashes between them. */
        private fun encodePath(path: String): String =
            path.split('/').joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
    }
}

/**
 * The libretro-thumbnails repository for this system, or null if there's
 * none we can use.
 *
 * - Switch has no repository.
 * - Arcade files have short code names ("sf2.zip"), but the pictures are
 *   named after the full title, so they need a separate name list.
 *
 * A `when` over an enum must list every value, so adding a Platform without
 * a line here is a build error rather than a silent gap.
 */
val Platform.thumbnailRepo: String?
    get() = when (this) {
        Platform.NES -> "Nintendo_-_Nintendo_Entertainment_System"
        Platform.SNES -> "Nintendo_-_Super_Nintendo_Entertainment_System"
        Platform.N64 -> "Nintendo_-_Nintendo_64"
        Platform.GB -> "Nintendo_-_Game_Boy"
        Platform.GBC -> "Nintendo_-_Game_Boy_Color"
        Platform.GBA -> "Nintendo_-_Game_Boy_Advance"
        Platform.NDS -> "Nintendo_-_Nintendo_DS"
        Platform.N3DS -> "Nintendo_-_Nintendo_3DS"
        Platform.GAMECUBE -> "Nintendo_-_GameCube"
        Platform.WII -> "Nintendo_-_Wii"
        Platform.MASTER_SYSTEM -> "Sega_-_Master_System_-_Mark_III"
        Platform.GENESIS -> "Sega_-_Mega_Drive_-_Genesis"
        Platform.GAME_GEAR -> "Sega_-_Game_Gear"
        Platform.SEGA_CD -> "Sega_-_Mega-CD_-_Sega_CD"
        Platform.SATURN -> "Sega_-_Saturn"
        Platform.DREAMCAST -> "Sega_-_Dreamcast"
        Platform.PC_ENGINE -> "NEC_-_PC_Engine_-_TurboGrafx_16"
        Platform.PS1 -> "Sony_-_PlayStation"
        Platform.PS2 -> "Sony_-_PlayStation_2"
        Platform.PSP -> "Sony_-_PlayStation_Portable"
        Platform.SWITCH -> null
        Platform.ARCADE -> null
    }
