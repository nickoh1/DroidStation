package io.github.nickoh1.droidstation.data.artwork

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThumbnailMatcherTest {

    private val names = setOf(
        "Neon Drift (USA)",
        "Neon Drift (Europe)",
        "Neon Drift (Japan)",
        "Neon Drift (USA) (Demo)",
        "Neon Drift 2 (USA)",
        "Moss Knight (Europe) (En,Fr,De)",
        "Moss Knight (Japan)",
        "Ember Crown (USA) (Disc 1)",
        "Ember Crown (USA) (Disc 2)",
        "Asterix _ Obelix (Europe)",
        "Legend of Zelda, The - Deep Signal (USA)",
    )

    @Test
    fun `a standard file name is a direct hit`() {
        assertEquals("Neon Drift (Europe)", ThumbnailMatcher.bestName("Neon Drift (Europe).chd", names))
    }

    @Test
    fun `characters libretro can't use in file names become underscores`() {
        assertEquals("Asterix _ Obelix (Europe)", ThumbnailMatcher.bestName("Asterix & Obelix (Europe).zip", names))
    }

    @Test
    fun `without tags, the USA release is preferred and demos are avoided`() {
        assertEquals("Neon Drift (USA)", ThumbnailMatcher.bestName("Neon Drift.cue", names))
    }

    @Test
    fun `a different version of the same game is better than nothing`() {
        assertEquals("Neon Drift (USA)", ThumbnailMatcher.bestName("Neon Drift (USA) (Rev 1).bin", names))
        // Europe over Japan when neither matches our tags.
        assertEquals("Moss Knight (Europe) (En,Fr,De)", ThumbnailMatcher.bestName("Moss Knight (Brazil).sfc", names))
    }

    @Test
    fun `the right disc is picked`() {
        assertEquals("Ember Crown (USA) (Disc 2)", ThumbnailMatcher.bestName("Ember Crown (Disc 2).chd", names))
        // An .m3u playlist has no disc number: disc 1.
        assertEquals("Ember Crown (USA) (Disc 1)", ThumbnailMatcher.bestName("Ember Crown (USA).m3u", names))
    }

    @Test
    fun `where The goes in the title does not matter`() {
        assertEquals(
            "Legend of Zelda, The - Deep Signal (USA)",
            ThumbnailMatcher.bestName("The Legend of Zelda - Deep Signal.z64", names),
        )
    }

    @Test
    fun `a sequel or unrelated game is not taken`() {
        assertNull(ThumbnailMatcher.bestName("Neon Drift 3.cue", names))
        assertNull(ThumbnailMatcher.bestName("Frostline (USA).iso", names))
    }
}
