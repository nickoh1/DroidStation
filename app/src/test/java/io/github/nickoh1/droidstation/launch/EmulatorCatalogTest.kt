package io.github.nickoh1.droidstation.launch

import io.github.nickoh1.droidstation.data.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EmulatorCatalogTest {

    @Test
    fun everySystemHasAnEmulator() {
        for (platform in Platform.entries) {
            assertTrue("$platform has no emulator", EmulatorCatalog.forPlatform(platform).isNotEmpty())
        }
    }

    /** Ids are saved as the player's choice, so two emulators must never share one. */
    @Test
    fun idsAreUniqueAndFindable() {
        for (platform in Platform.entries) {
            val emulators = EmulatorCatalog.forPlatform(platform)
            assertEquals("$platform has duplicate ids", emulators.size, emulators.map { it.id }.toSet().size)
            for (emulator in emulators) {
                assertEquals(emulator, EmulatorCatalog.byId(platform, emulator.id))
            }
        }
    }

    /**
     * Android hides apps that aren't listed in the manifest's <queries>, and
     * then we'd think the emulator isn't installed. This catches a package
     * added to the catalog but forgotten in the manifest (or the other way round).
     */
    @Test
    fun manifestListsEveryEmulatorPackage() {
        // Unit tests run with the app module folder as the working directory.
        val manifest = File("src/main/AndroidManifest.xml").readText()
        val queries = manifest.substringAfter("<queries>").substringBefore("</queries>")
        val listed = Regex("""<package android:name="([^"]+)"""").findAll(queries).map { it.groupValues[1] }.toSet()

        assertEquals(EmulatorCatalog.allPackages, listed)
    }
}
