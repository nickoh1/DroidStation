package io.github.nickoh1.droidstation.launch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EmulatorChoiceTest {

    @Test
    fun otherAppIdRoundTrips() {
        val app = EmulatorApp("com.example.emu", "com.example.emu.ui.MainActivity")
        val id = EmulatorChoice.OtherApp(app, "Example").id
        assertEquals(app, EmulatorChoice.otherAppFromId(id))
    }

    @Test
    fun knownEmulatorIdsAreNotOtherApps() {
        assertNull(EmulatorChoice.otherAppFromId("duckstation"))
        assertNull(EmulatorChoice.otherAppFromId("retroarch/snes9x"))
    }

    @Test
    fun brokenOtherAppIdsAreIgnored() {
        assertNull(EmulatorChoice.otherAppFromId("app:"))
        assertNull(EmulatorChoice.otherAppFromId("app:com.example.emu"))
        assertNull(EmulatorChoice.otherAppFromId("app:com.example.emu/"))
    }
}
