package io.github.nickoh1.droidstation.ui.home

import io.github.nickoh1.droidstation.data.Game
import io.github.nickoh1.droidstation.data.Platform

/**
 * One tab in the home screen's top bar: every game, the recently played
 * ones, the favorites, or the games of one system (a "collection").
 *
 * A `sealed interface` is a closed family of types: every HomeTab is one of
 * the four below and nothing else, so a `when` over them needs no `else`.
 * `data object` is a singleton (there's only one "All" tab) that still gets
 * a readable toString(), handy in tests.
 */
sealed interface HomeTab {
    /** Every game, plus the "add folder" tile. */
    data object All : HomeTab

    /** The last [RECENT_LIMIT] games played, newest first. */
    data object Recent : HomeTab

    data object Favorites : HomeTab

    /** The games of one system, e.g. every PS2 game. */
    data class System(val platform: Platform) : HomeTab

    /**
     * A short text that stands for this tab, e.g. "all" or "system:PS2".
     * rememberSaveable can only keep simple values (text, numbers...) when
     * the screen is rebuilt, so we save this instead of the tab itself.
     */
    val key: String
        get() = when (this) {
            All -> "all"
            Recent -> "recent"
            Favorites -> "favorites"
            is System -> "system:${platform.name}"
        }

    /** The games this tab shows: by title, except Recent, which goes by date. */
    fun gamesIn(library: List<Game>): List<Game> = when (this) {
        All -> library
        // Keep only games that were played, put the newest first, and cut
        // the list off after RECENT_LIMIT games.
        Recent -> library
            .filter { it.lastPlayedAt != null }
            .sortedByDescending { it.lastPlayedAt }
            .take(RECENT_LIMIT)
        Favorites -> library.filter { it.isFavorite }
        is System -> library.filter { it.platform == platform }
    }
}

/**
 * The tabs to show for [library]: Games, Recent, Favorites, then one tab for each
 * system that has at least one game, in the order of the [Platform] list
 * (which groups systems by maker and age: NES, SNES, N64...).
 */
fun homeTabs(library: List<Game>): List<HomeTab> {
    val platformsInLibrary = library.map { it.platform }.toSet()
    val systemTabs = Platform.entries
        .filter { it in platformsInLibrary }
        .map { HomeTab.System(it) }
    return listOf(HomeTab.All, HomeTab.Recent, HomeTab.Favorites) + systemTabs
}

/** How many games the Recent tab shows. */
const val RECENT_LIMIT = 10

/**
 * The tab saved as [key], or the Games tab if there's no such tab any more
 * (e.g. the last game of that system was deleted).
 */
fun List<HomeTab>.tabForKey(key: String): HomeTab = firstOrNull { it.key == key } ?: HomeTab.All
