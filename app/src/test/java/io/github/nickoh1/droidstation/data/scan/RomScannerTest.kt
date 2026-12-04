package io.github.nickoh1.droidstation.data.scan

import io.github.nickoh1.droidstation.data.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RomScannerTest {

    @Test
    fun switchFilesAreFoundAnywhere() {
        // .nsp and .xci are Switch-only, so no "switch" folder is needed.
        assertEquals(Platform.SWITCH, RomScanner.detectPlatform("nsp", platformHint = null))
        assertEquals(Platform.SWITCH, RomScanner.detectPlatform("xci", platformHint = null))
        // Pieces of unpacked games are not games.
        assertNull(RomScanner.detectPlatform("nca", platformHint = Platform.SWITCH))
    }

    @Test
    fun baseGamesAreKept() {
        assertFalse(RomScanner.isSwitchAddOn("Moss Knight [0100ABC001234000][v0].nsp"))
        assertFalse(RomScanner.isSwitchAddOn("Moss Knight (USA).xci"))
        // A word that only looks like a tag doesn't count.
        assertFalse(RomScanner.isSwitchAddOn("Update Quest.nsp"))
    }

    @Test
    fun updatesAndDlcAreHidden() {
        assertTrue(RomScanner.isSwitchAddOn("Moss Knight [0100ABC001234800][v65536].nsp"))
        assertTrue(RomScanner.isSwitchAddOn("Moss Knight Extra Levels [0100ABC001235001][v0].nsp"))
        assertTrue(RomScanner.isSwitchAddOn("Moss Knight [UPD].nsp"))
        assertTrue(RomScanner.isSwitchAddOn("Moss Knight (DLC).nsp"))
    }

    @Test
    fun titleIdIsLeftOutOfTheTitle() {
        assertEquals("Moss Knight", RomScanner.titleFromFileName("Moss Knight [0100ABC001234000][v0].nsp"))
    }
}
