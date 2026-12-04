package io.github.nickoh1.droidstation.data

/**
 * The systems DroidStation knows about, and how to recognise their games.
 *
 * An `enum class` is a fixed list of values. Room can store an enum in the
 * database by itself (it saves the name, e.g. "PS1", as text).
 *
 * How the scanner picks a platform for a file (see RomScanner):
 *  1. If the file sits inside a folder named after a system ("psx", "snes",
 *     "Game Boy Advance"...), that system wins, as long as the file type
 *     makes sense for it. This is how ".zip" or ".chd" files get sorted.
 *  2. Otherwise (or if that system doesn't use this file type) the file
 *     extension decides, but only if exactly one system uses it
 *     (".gba" can only be Game Boy Advance; ".iso" could be many).
 *  3. Anything else is skipped, and so are folders for systems we can't
 *     run yet ("ps4", "xbox"...).
 */
enum class Platform(
    /** Short name shown in the UI. */
    val shortName: String,
    /** Folder names that point to this system. Stored lowercase with spaces and symbols removed. */
    folderNames: Set<String>,
    /** File extensions (lowercase, no dot) this system's games can have. */
    val extensions: Set<String>,
) {
    NES("NES", setOf("nes", "famicom", "fds", "nintendoentertainmentsystem"), setOf("nes", "fds", "unf") + ARCHIVES),
    SNES("SNES", setOf("snes", "sfc", "superfamicom", "supernintendo", "supernes"), setOf("sfc", "smc") + ARCHIVES),
    N64("N64", setOf("n64", "nintendo64"), setOf("n64", "z64", "v64") + ARCHIVES),
    GB("GB", setOf("gb", "gameboy"), setOf("gb") + ARCHIVES),
    GBC("GBC", setOf("gbc", "gameboycolor"), setOf("gbc") + ARCHIVES),
    GBA("GBA", setOf("gba", "gameboyadvance"), setOf("gba") + ARCHIVES),
    NDS("DS", setOf("nds", "ds", "nintendods"), setOf("nds") + ARCHIVES),
    N3DS("3DS", setOf("3ds", "n3ds", "nintendo3ds"), setOf("3ds", "cci", "cia")),
    GAMECUBE("GameCube", setOf("gc", "gamecube", "ngc"), setOf("gcm", "gcz", "ciso", "rvz") + DISCS),
    WII("Wii", setOf("wii"), setOf("wbfs", "wad", "rvz") + DISCS),
    MASTER_SYSTEM("Master System", setOf("mastersystem", "sms"), setOf("sms") + ARCHIVES),
    GENESIS("Genesis", setOf("genesis", "megadrive", "md"), setOf("md", "gen", "smd", "bin") + ARCHIVES),
    GAME_GEAR("Game Gear", setOf("gamegear", "gg"), setOf("gg") + ARCHIVES),
    SEGA_CD("Sega CD", setOf("segacd", "megacd"), DISCS),
    SATURN("Saturn", setOf("saturn", "segasaturn"), DISCS),
    DREAMCAST("Dreamcast", setOf("dreamcast", "dc"), setOf("gdi", "cdi") + DISCS),
    PC_ENGINE("PC Engine", setOf("pcengine", "pce", "tg16", "turbografx16"), setOf("pce") + ARCHIVES),
    PS1("PS1", setOf("psx", "ps1", "playstation", "playstation1"), setOf("pbp") + DISCS),
    PS2("PS2", setOf("ps2", "playstation2"), DISCS),
    PSP("PSP", setOf("psp", "playstationportable"), setOf("cso") + DISCS),
    // Only whole-game files: .nsp (eShop format), .xci (cartridge dump) and
    // .nro (homebrew). Not .nca: an unpacked game is dozens of .nca files,
    // so each one would show up as its own "game".
    SWITCH("Switch", setOf("switch", "nintendoswitch"), setOf("nsp", "xci", "nro")),
    ARCADE("Arcade", setOf("arcade", "mame", "fbneo", "fba", "finalburn", "neogeo", "cps1", "cps2", "cps3"), ARCHIVES + "chd"),
    ;

    val folderNames: Set<String> = folderNames.map(::normalizeFolderName).toSet()

    companion object {
        /** Finds the system a folder is named after, e.g. "PSX" or "Game Boy Advance". */
        fun fromFolderName(name: String): Platform? {
            val normalized = normalizeFolderName(name)
            return entries.firstOrNull { normalized in it.folderNames }
        }

        /**
         * The one system that uses this extension, or null if none or several
         * do, or if the extension is too generic to trust on its own.
         */
        fun fromExtension(extension: String): Platform? =
            if (extension in FOLDER_ONLY_EXTENSIONS) null
            else entries.filter { extension in it.extensions }.singleOrNull()

        /**
         * True for folders named after systems DroidStation can't run, like
         * "ps4" or "xbox". Their game dumps hold thousands of internal data
         * files, so the scanner skips them instead of digging through them.
         */
        fun isUnsupportedSystemFolder(name: String): Boolean =
            normalizeFolderName(name) in UNSUPPORTED_SYSTEM_FOLDERS
    }
}

/** "Game Boy Advance" and "game_boy-advance" both become "gameboyadvance". */
private fun normalizeFolderName(name: String): String =
    name.lowercase().filter { it.isLetterOrDigit() }

// Extensions shared by many systems. On their own they say nothing about the
// platform, so they only count inside a folder named after a system.
//
// These and normalizeFolderName live outside the enum on purpose: Kotlin
// builds all the enum values (PS1, SNES...) BEFORE the companion object, so
// code in an enum's constructor that uses the companion finds it still null
// and crashes.
private val ARCHIVES = setOf("zip", "7z")
private val DISCS = setOf("iso", "bin", "cue", "chd", "img", "ccd", "m3u")

// Only one system on our list uses these, but other games keep data files
// with the same extension (e.g. the many .wad files inside a PS4 game dump).
// So they also need a folder named after the system.
private val FOLDER_ONLY_EXTENSIONS = setOf("wad")

private val UNSUPPORTED_SYSTEM_FOLDERS = setOf(
    "ps3", "playstation3", "ps4", "playstation4", "ps5", "playstation5",
    "switch2", "xbox", "xbox360", "xboxone", "xboxseries",
)
