package io.github.nickoh1.droidstation.data.artwork

import android.util.JsonReader
import android.util.JsonToken
import java.io.IOException
import java.io.InputStreamReader

/** The pictures for one Switch game: its eShop icon, and a background. */
data class SwitchArt(val iconUrl: String, val backgroundUrl: String?)

/**
 * Switch pictures from titledb (github.com/blawar/titledb), a public list
 * of every game on Nintendo's eShop with links to its official images.
 * No account or key is needed.
 *
 * The list is one big JSON file, about 90 MB for the US region:
 *
 * { "70010000000025": {
 *     "id": "01007EF00011E000",                 <- the title id
 *     "name": "The Legend of Zelda™: Breath of the Wild",
 *     "iconUrl": "https://img-eshop.cdn.nintendo.net/i/....jpg",   <- square icon
 *     "bannerUrl": "https://img-eshop.cdn.nintendo.net/i/....jpg", <- wide key art
 *     "screenshots": [ "https://...", ... ],
 *     "isDemo": false, ...
 *   }, ... }
 *
 * Holding all of that in memory at once would be too much for a phone, so
 * it's read entry by entry as it downloads (a "streaming" reader), keeping
 * only the entries for games in the library. Nothing is saved to storage.
 */
class SwitchTitleDb {

    /**
     * Downloads the list and finds pictures for [games]. Returns the art
     * per [SwitchGame.key], or null if the list couldn't be downloaded or
     * [keepGoing] said to stop.
     *
     * @throws IOException if there's no connection or it breaks off.
     */
    @Throws(IOException::class)
    fun findArt(games: List<SwitchGame>, keepGoing: () -> Boolean = { true }): Map<Long, SwitchArt>? {
        val index = SwitchTitleIndex(games)
        val finished = httpStream(LIST_URL) { stream ->
            JsonReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                reader.beginObject()
                while (reader.hasNext()) {
                    if (!keepGoing()) return@httpStream false
                    reader.nextName() // the eShop number; the title id inside is what we use
                    readEntry(reader)?.let(index::offer)
                }
                reader.endObject()
            }
            true
        }
        return if (finished == true) index.results() else null
    }

    /** Reads one game's entry, keeping only the fields we use. Null for anything unusable. */
    private fun readEntry(reader: JsonReader): TitleEntry? {
        if (reader.peek() != JsonToken.BEGIN_OBJECT) {
            reader.skipValue()
            return null
        }
        var id: String? = null
        var name: String? = null
        var iconUrl: String? = null
        var bannerUrl: String? = null
        var screenshot: String? = null
        var isDemo = false
        reader.beginObject()
        while (reader.hasNext()) {
            val field = reader.nextName()
            // Many fields can be null, which needs its own read call.
            if (reader.peek() == JsonToken.NULL) {
                reader.nextNull()
                continue
            }
            when (field) {
                "id" -> id = reader.nextString()
                "name" -> name = reader.nextString()
                "iconUrl" -> iconUrl = reader.nextString()
                "bannerUrl" -> bannerUrl = reader.nextString()
                "isDemo" -> isDemo = reader.peek() == JsonToken.BOOLEAN && reader.nextBoolean()
                "screenshots" -> screenshot = firstString(reader)
                else -> reader.skipValue() // descriptions, ratings... we don't need them
            }
        }
        reader.endObject()
        if (id == null || name == null || iconUrl.isNullOrBlank() || isDemo) return null
        return TitleEntry(id, name, iconUrl, bannerUrl ?: screenshot)
    }

    /** The first text in a JSON array (or null), skipping the rest. */
    private fun firstString(reader: JsonReader): String? {
        if (reader.peek() != JsonToken.BEGIN_ARRAY) {
            reader.skipValue()
            return null
        }
        var first: String? = null
        reader.beginArray()
        while (reader.hasNext()) {
            if (first == null && reader.peek() == JsonToken.STRING) first = reader.nextString() else reader.skipValue()
        }
        reader.endArray()
        return first
    }

    private companion object {
        const val LIST_URL = "https://raw.githubusercontent.com/blawar/titledb/master/US.en.json"
    }
}

/** A Switch game to find pictures for. [key] is ours to choose (the game's database id). */
data class SwitchGame(val key: Long, val fileName: String)

/** The parts of a titledb entry we use. [backgroundUrl] is the banner, or else the first screenshot. */
internal data class TitleEntry(val id: String, val name: String, val iconUrl: String, val backgroundUrl: String?)

/**
 * Matches titledb entries to the library's Switch games, one entry at a
 * time, so the big list never has to be in memory. Kept apart from the
 * downloading so unit tests can feed it entries directly.
 *
 * A game is matched by the title id in its file name ("[0100F2C0115B6000]"),
 * which is exact. Files without one are matched by name instead,
 * ignoring case, accents and symbols: "Pokemon Legends Arceus" finds
 * "Pokémon™ Legends: Arceus". A title-id match always wins over a name match.
 */
internal class SwitchTitleIndex(games: List<SwitchGame>) {
    private val keysByTitleId = mutableMapOf<String, MutableList<Long>>()
    private val keysByName = mutableMapOf<String, MutableList<Long>>()
    private val byTitleId = mutableMapOf<Long, SwitchArt>()
    private val byName = mutableMapOf<Long, SwitchArt>()

    init {
        for (game in games) {
            val titleId = titleIdOf(game.fileName)
            if (titleId != null) {
                keysByTitleId.getOrPut(titleId) { mutableListOf() } += game.key
            } else {
                val name = ThumbnailMatcher.baseTitle(game.fileName.substringBeforeLast('.'))
                if (name.isNotEmpty()) keysByName.getOrPut(name) { mutableListOf() } += game.key
            }
        }
    }

    fun offer(entry: TitleEntry) {
        // Title ids ending in 000 are base games; others are updates and DLC.
        val id = entry.id.uppercase()
        if (!id.endsWith("000")) return
        val art = SwitchArt(entry.iconUrl, entry.backgroundUrl)
        keysByTitleId[id]?.forEach { byTitleId.putIfAbsent(it, art) }
        keysByName[ThumbnailMatcher.baseTitle(entry.name)]?.forEach { byName.putIfAbsent(it, art) }
    }

    fun results(): Map<Long, SwitchArt> = byName + byTitleId // on the same key, the right-hand map wins

    companion object {
        private val TITLE_ID = Regex("""\[([0-9a-fA-F]{16})]""")

        /** "Zelda [0100F2C0115B6000] [v720896].xci" -> "0100F2C0115B6000", or null. */
        fun titleIdOf(fileName: String): String? = TITLE_ID.find(fileName)?.groupValues?.get(1)?.uppercase()
    }
}
