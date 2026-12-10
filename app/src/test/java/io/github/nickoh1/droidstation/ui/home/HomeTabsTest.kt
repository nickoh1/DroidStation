package io.github.nickoh1.droidstation.ui.home

import io.github.nickoh1.droidstation.data.Game
import io.github.nickoh1.droidstation.data.Platform
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeTabsTest {

    private fun game(id: Long, platform: Platform, favorite: Boolean = false, playedAt: Long? = null) = Game(
        id = id,
        title = "Game $id",
        platform = platform,
        uri = "test://$id",
        fileName = "game$id",
        folderUri = "test://",
        isFavorite = favorite,
        lastPlayedAt = playedAt,
    )

    private val library = listOf(
        game(1, Platform.SWITCH, playedAt = 100),
        game(2, Platform.PS2, favorite = true),
        game(3, Platform.GBA, playedAt = 300),
        game(4, Platform.PS2),
    )

    @Test
    fun systemTabsFollowThePlatformOrderAndSkipEmptySystems() {
        assertEquals(
            listOf(
                HomeTab.All,
                HomeTab.Recent,
                HomeTab.Favorites,
                HomeTab.System(Platform.GBA),
                HomeTab.System(Platform.PS2),
                HomeTab.System(Platform.SWITCH),
            ),
            homeTabs(library),
        )
    }

    @Test
    fun emptyLibraryStillHasGamesRecentAndFavorites() {
        assertEquals(listOf(HomeTab.All, HomeTab.Recent, HomeTab.Favorites), homeTabs(emptyList()))
    }

    @Test
    fun eachTabShowsItsGames() {
        assertEquals(listOf(1L, 2L, 3L, 4L), HomeTab.All.gamesIn(library).map { it.id })
        assertEquals(listOf(2L), HomeTab.Favorites.gamesIn(library).map { it.id })
        assertEquals(listOf(2L, 4L), HomeTab.System(Platform.PS2).gamesIn(library).map { it.id })
    }

    @Test
    fun recentShowsPlayedGamesNewestFirst() {
        assertEquals(listOf(3L, 1L), HomeTab.Recent.gamesIn(library).map { it.id })
    }

    @Test
    fun recentKeepsOnlyTheNewestGames() {
        val many = (1L..15L).map { game(it, Platform.GBA, playedAt = it) }
        val recent = HomeTab.Recent.gamesIn(many).map { it.id }
        assertEquals(RECENT_LIMIT, recent.size)
        assertEquals(15L, recent.first())
    }

    @Test
    fun savedKeysFindTheirTab() {
        val tabs = homeTabs(library)
        for (tab in tabs) assertEquals(tab, tabs.tabForKey(tab.key))
    }

    @Test
    fun aTabThatIsGoneFallsBackToGames() {
        assertEquals(HomeTab.All, homeTabs(library).tabForKey(HomeTab.System(Platform.N64).key))
        assertEquals(HomeTab.All, homeTabs(library).tabForKey("nonsense"))
    }
}
