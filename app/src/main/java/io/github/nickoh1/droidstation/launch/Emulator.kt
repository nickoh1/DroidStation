package io.github.nickoh1.droidstation.launch

import android.content.Intent

/**
 * One installable build of an emulator: its package name (the app's unique
 * id on the device) and the full class name of the screen that boots a game.
 *
 * Some emulators come in several builds (e.g. PPSSPP and PPSSPP Gold). Each
 * build has its own package name, so an [Emulator] lists all of them.
 */
data class EmulatorApp(val packageName: String, val activity: String)

/**
 * How an emulator wants to be told which game to run.
 *
 * Every emulator app picks its own way, so there is no single standard.
 * A `sealed interface` is a closed list of types: the compiler knows every
 * kind of RomHandoff, so a `when` over them must handle all three.
 */
sealed interface RomHandoff {
    /**
     * RetroArch: a real file path (e.g. /storage/emulated/0/ROMs/snes/Game.sfc)
     * plus the "core" to load. A core is one emulator living inside
     * RetroArch; [core] is its name, e.g. "snes9x".
     */
    data class RetroArchCore(val core: String) : RomHandoff

    /** The game's content:// URI goes in an intent "extra" called [key]. */
    data class UriExtra(
        val key: String,
        val action: String? = null,
        val category: String? = null,
        /** Extra on/off switches some emulators read, e.g. "don't resume the last save state". */
        val booleans: Map<String, Boolean> = emptyMap(),
    ) : RomHandoff

    /** The game's content:// URI goes in the intent's data, like opening a file. */
    data class UriData(
        val action: String? = Intent.ACTION_VIEW,
        val category: String? = null,
    ) : RomHandoff
}

/**
 * An emulator DroidStation knows how to start.
 *
 * @param id a name that never changes, used to save the player's choice
 *   (see EmulatorSettings). Renaming an id forgets that choice.
 * @param clearTask close a game the emulator is already running before
 *   starting the new one. Without it, some emulators just come back to the
 *   front still playing the old game.
 */
data class Emulator(
    val id: String,
    val name: String,
    val apps: List<EmulatorApp>,
    val handoff: RomHandoff,
    val clearTask: Boolean = true,
)
