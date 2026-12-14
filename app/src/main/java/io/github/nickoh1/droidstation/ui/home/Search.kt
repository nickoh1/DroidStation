package io.github.nickoh1.droidstation.ui.home

import io.github.nickoh1.droidstation.data.Game
import java.text.Normalizer

/**
 * The games in [library] whose title has every word of [query], in any
 * order: "kart mario" finds "Mario Kart 8". A word counts as soon as it
 * starts a word of the title, so "mar ka" finds it too, while typing. Case, accents and
 * punctuation don't matter, so "pokemon" finds "Pokémon" and "zelda
 * links" finds "Zelda: Link's Awakening". An empty query finds everything.
 * The games keep their order (by title, as the library sorts them).
 */
fun searchGames(library: List<Game>, query: String): List<Game> {
    val words = searchWords(query)
    if (words.isEmpty()) return library
    return library.filter { game ->
        val titleWords = searchWords(game.title)
        words.all { word -> titleWords.any { it.startsWith(word) } }
    }
}

/**
 * Splits [text] into plain lowercase words: "Pokémon: Let's Go!" becomes
 * [pokemon, lets, go].
 */
internal fun searchWords(text: String): List<String> =
    // NFD splits "é" into "e" plus an accent mark; \p{M} then removes the
    // marks. Apostrophes are dropped so "Link's" matches "links"; any other
    // punctuation separates words.
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}"), "")
        .replace("'", "")
        .replace("’", "")
        .lowercase()
        .split(Regex("[^\\p{L}\\p{N}]+"))
        .filter { it.isNotEmpty() }
