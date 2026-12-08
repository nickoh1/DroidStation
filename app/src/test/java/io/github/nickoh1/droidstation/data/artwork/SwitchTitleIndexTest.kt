package io.github.nickoh1.droidstation.data.artwork

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SwitchTitleIndexTest {

    private fun entry(id: String, name: String, icon: String = "icon-$id", background: String? = "bg-$id") =
        TitleEntry(id, name, icon, background)

    @Test
    fun `the title id in the file name finds the game`() {
        val index = SwitchTitleIndex(listOf(SwitchGame(1, "Zelda Tears [0100F2C0115B6000] [v720896] (1G+1U).xci")))
        index.offer(entry("0100F2C0115B6000", "The Legend of Zelda™: Tears of the Kingdom"))
        assertEquals(SwitchArt("icon-0100F2C0115B6000", "bg-0100F2C0115B6000"), index.results()[1])
    }

    @Test
    fun `without a title id, the name is matched ignoring accents and symbols`() {
        val index = SwitchTitleIndex(
            listOf(
                SwitchGame(1, "Pokemon Legends Arceus.xci"),
                SwitchGame(2, "Pokemon Mystery Dungeon Rescue Team DX (RPK).xci"),
            ),
        )
        index.offer(entry("01001F5010DFA000", "Pokémon™ Legends: Arceus"))
        index.offer(entry("01003D200BAA2000", "Pokémon™ Mystery Dungeon: Rescue Team DX"))
        assertEquals("icon-01001F5010DFA000", index.results()[1]?.iconUrl)
        assertEquals("icon-01003D200BAA2000", index.results()[2]?.iconUrl)
    }

    @Test
    fun `updates and DLC entries are ignored`() {
        val index = SwitchTitleIndex(listOf(SwitchGame(1, "Neon Drift.nsp")))
        index.offer(entry("0100AAAA00000800", "Neon Drift")) // an update's id
        assertNull(index.results()[1])
    }

    @Test
    fun `a title id match beats a name match`() {
        val index = SwitchTitleIndex(listOf(SwitchGame(1, "Neon Drift [0100BBBB00000000].nsp")))
        index.offer(entry("0100CCCC00000000", "Neon Drift"))
        index.offer(entry("0100BBBB00000000", "Neon Drift: Turbo Edition"))
        assertEquals("icon-0100BBBB00000000", index.results()[1]?.iconUrl)
    }

    @Test
    fun `reads title ids from file names`() {
        assertEquals("01007EF00011E000", SwitchTitleIndex.titleIdOf("Zelda BotW [01007ef00011e000] [v1114112].xci"))
        assertNull(SwitchTitleIndex.titleIdOf("Pokemon Brilliant Diamond.nsp"))
    }
}
