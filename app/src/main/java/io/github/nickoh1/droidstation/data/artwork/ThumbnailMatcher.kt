package io.github.nickoh1.droidstation.data.artwork

import java.text.Normalizer

/**
 * Finds the libretro picture name for a ROM file.
 *
 * libretro names pictures after the standard ("No-Intro" / "Redump") game
 * names, like "Crash Bandicoot (USA)" or "Asterix _ Obelix (Europe)". If
 * the ROM has its standard name, it's a direct hit. Otherwise we look for
 * pictures of the same game and pick the closest version.
 */
object ThumbnailMatcher {

    /**
     * The best name from [available] (picture names without ".png") for
     * [fileName], or null if none is the same game.
     */
    fun bestName(fileName: String, available: Collection<String>): String? {
        val stem = fileName.substringBeforeLast('.')

        // 1. The exact name. File names can't hold & * / : ` < > ? \ | on
        //    every system, so libretro writes them as "_".
        val exact = safeName(stem)
        if (exact in available) return exact

        // 2. Same game title, any version: "Crash Bandicoot" finds
        //    "Crash Bandicoot (USA)", "Crash Bandicoot (Europe)"...
        val title = baseTitle(stem)
        if (title.isEmpty()) return null
        val ourTags = tags(stem)
        return available
            .filter { baseTitle(it) == title }
            // The highest score wins; on a tie, the shortest name (fewest extra tags).
            .maxWithOrNull(compareBy<String> { score(it, ourTags) }.thenByDescending { it.length })
    }

    /** The exact name libretro would use for [stem]. */
    fun safeName(stem: String): String = stem.replace(UNSAFE_CHARACTERS, "_")

    /**
     * The title without tags and accents, reduced to letters and digits,
     * without the word "the": "The Legend of Zelda (USA) [!]" and
     * "Legend of Zelda, The (USA)" both become "legendofzelda".
     */
    internal fun baseTitle(name: String): String =
        // NFD splits "é" into "e" plus an accent mark, and \p{M} removes the
        // marks, so "Pokémon" and "Pokemon" become the same.
        Normalizer.normalize(name.substringBefore(" (").substringBefore(" ["), Normalizer.Form.NFD)
            .replace(Regex("""\p{M}"""), "")
            .lowercase()
            .split(Regex("""[^\p{L}\p{N}]+"""))
            .filter { it.isNotEmpty() && it != "the" }
            .joinToString("")

    /** The tags in brackets, e.g. ["USA", "Disc 1"] for "Game (USA) (Disc 1)". */
    internal fun tags(name: String): Set<String> =
        TAG.findAll(name).map { it.groupValues[1].lowercase() }.toSet()

    private fun score(candidate: String, ourTags: Set<String>): Int {
        val theirTags = tags(candidate)
        var score = 0
        // Same region, disc number, revision... as our file: strongly preferred.
        score += 10 * theirTags.count { it in ourTags }
        // Otherwise the most common English releases first.
        score += when {
            theirTags.any { "usa" in it } -> 3
            theirTags.any { "world" in it } -> 2
            theirTags.any { "europe" in it } -> 1
            else -> 0
        }
        // Avoid unfinished versions, unless that's what we have.
        score -= 20 * theirTags.count { tag -> PRERELEASE.any { it in tag } && tag !in ourTags }
        return score
    }

    private val UNSAFE_CHARACTERS = Regex("""[&*/:`<>?\\|]""")
    private val TAG = Regex("""[(\[]([^)\]]+)[)\]]""")
    private val PRERELEASE = listOf("demo", "beta", "proto", "sample", "kiosk", "preview")
}
