package io.github.nickoh1.droidstation.launch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Unit tests: small checks that run on the computer (gradlew test), with no
 * device. Each @Test function is one check; assertEquals(expected, actual)
 * fails the test if the two differ.
 */
class RomPathsTest {
    private val storage = RomPaths.EXTERNAL_STORAGE_AUTHORITY

    @Test
    fun internalStorage() {
        assertEquals(
            "/storage/emulated/0/ROMs/snes/Moss Knight.sfc",
            RomPaths.filePath(storage, "primary:ROMs/snes/Moss Knight.sfc"),
        )
    }

    @Test
    fun sdCard() {
        assertEquals(
            "/storage/7233-608C/ROMS/psx/Neon Drift (USA).cue",
            RomPaths.filePath(storage, "7233-608C:ROMS/psx/Neon Drift (USA).cue"),
        )
    }

    @Test
    fun documentsShortcut() {
        assertEquals("/storage/emulated/0/Documents/gba/a.gba", RomPaths.filePath(storage, "home:gba/a.gba"))
    }

    @Test
    fun volumeRoot() {
        assertEquals("/storage/emulated/0", RomPaths.filePath(storage, "primary:"))
    }

    @Test
    fun otherProvidersHaveNoPath() {
        assertNull(RomPaths.filePath("com.google.android.apps.docs.storage", "acc=1;doc=encoded=abc"))
        assertNull(RomPaths.filePath(null, "primary:ROMs/a.gba"))
    }

    @Test
    fun idWithoutVolumeHasNoPath() {
        assertNull(RomPaths.filePath(storage, "ROMs/a.gba"))
    }
}
