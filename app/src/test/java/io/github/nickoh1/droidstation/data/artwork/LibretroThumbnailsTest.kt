package io.github.nickoh1.droidstation.data.artwork

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LibretroThumbnailsTest {

    @Test
    fun `reads a GitHub tree listing`() {
        val json = JSONObject(
            """
            { "sha": "abc", "truncated": false, "tree": [
              { "path": "Named_Boxarts", "mode": "040000", "type": "tree", "sha": "111" },
              { "path": "Named_Snaps", "mode": "040000", "type": "tree", "sha": "222" }
            ] }
            """,
        )
        assertEquals(
            listOf(
                LibretroThumbnails.TreeEntry("Named_Boxarts", "111"),
                LibretroThumbnails.TreeEntry("Named_Snaps", "222"),
            ),
            LibretroThumbnails.treeEntries(json),
        )
    }

    @Test
    fun `a short text naming a png is a link, a picture is not`() {
        val link = "Aconcagua (Japan).png".toByteArray()
        assertEquals("Aconcagua (Japan).png", LibretroThumbnails.linkTarget(link))

        val png = byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 13, 10)
        assertNull(LibretroThumbnails.linkTarget(png))
        assertNull(LibretroThumbnails.linkTarget("404: Not Found".toByteArray()))
    }

    @Test
    fun `links are followed from the link's own folder`() {
        assertEquals(
            "Named_Boxarts/Aconcagua (Japan).png",
            LibretroThumbnails.resolveLink("Named_Boxarts/Aconcagua (Japan) (Disc 2).png", "Aconcagua (Japan).png"),
        )
        assertEquals(
            "Named_Snaps/Game (USA).png",
            LibretroThumbnails.resolveLink("Named_Boxarts/Game (Europe).png", "../Named_Snaps/Game (USA).png"),
        )
    }
}
