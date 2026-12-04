package io.github.nickoh1.droidstation.launch

import android.content.Intent
import io.github.nickoh1.droidstation.data.Platform

/**
 * Which emulators can run each system, best first.
 *
 * When the player starts a game, DroidStation goes down its system's list
 * and uses the first emulator that is installed. Standalone emulators come
 * first where they run the system better than RetroArch does (PS2,
 * GameCube, 3DS...); RetroArch is the fallback for almost everything.
 *
 * The package names, screens and intent extras match what each emulator
 * accepts from other launchers (the same ones ES-DE uses on Android).
 * Remember to list new packages in AndroidManifest.xml under <queries>,
 * or Android hides them from us.
 */
object EmulatorCatalog {

    fun forPlatform(platform: Platform): List<Emulator> = when (platform) {
        Platform.NES -> listOf(retroArch("FCEUmm", "fceumm"))
        Platform.SNES -> listOf(retroArch("Snes9x", "snes9x"))
        Platform.N64 -> listOf(retroArch("Mupen64Plus-Next", "mupen64plus_next_gles3"), M64PLUS_FZ)
        Platform.GB, Platform.GBC -> listOf(retroArch("Gambatte", "gambatte"))
        Platform.GBA -> listOf(retroArch("mGBA", "mgba"))
        Platform.NDS -> listOf(MELONDS, retroArch("melonDS DS", "melondsds"))
        Platform.N3DS -> listOf(AZAHAR, retroArch("Citra", "citra"))
        Platform.GAMECUBE, Platform.WII -> listOf(DOLPHIN, retroArch("Dolphin", "dolphin"))
        Platform.MASTER_SYSTEM, Platform.GENESIS, Platform.GAME_GEAR, Platform.SEGA_CD ->
            listOf(retroArch("Genesis Plus GX", "genesis_plus_gx"))
        Platform.SATURN -> listOf(retroArch("YabaSanshiro", "yabasanshiro"))
        Platform.DREAMCAST -> listOf(FLYCAST, REDREAM, retroArch("Flycast", "flycast"))
        Platform.PC_ENGINE -> listOf(retroArch("Beetle PCE Fast", "mednafen_pce_fast"))
        Platform.PS1 -> listOf(DUCKSTATION, retroArch("PCSX ReARMed", "pcsx_rearmed"))
        Platform.PS2 -> listOf(NETHERSX2, ARMSX2, retroArch("LRPS2", "pcsx2"))
        Platform.PSP -> listOf(PPSSPP, retroArch("PPSSPP", "ppsspp"))
        Platform.SWITCH -> listOf(EDEN, LEMON, KENJI_NX)
        Platform.ARCADE -> listOf(retroArch("FinalBurn Neo", "fbneo"))
    }

    /** Finds an emulator by its [Emulator.id], or null if there's none (e.g. it was removed). */
    fun byId(platform: Platform, id: String): Emulator? = forPlatform(platform).firstOrNull { it.id == id }

    /** Every package we might start. A unit test checks the manifest lists them all. */
    val allPackages: Set<String>
        get() = Platform.entries.flatMap(::forPlatform).flatMap { it.apps }.map { it.packageName }.toSet()

    // ---- RetroArch ----

    private const val RETROARCH_ACTIVITY = "com.retroarch.browser.retroactivity.RetroActivityFuture"

    /** The 64-bit build from retroarch.com first, then the 32-bit and Play Store builds. */
    private val RETROARCH_APPS = listOf("com.retroarch.aarch64", "com.retroarch.ra32", "com.retroarch")
        .map { EmulatorApp(it, RETROARCH_ACTIVITY) }

    private fun retroArch(coreName: String, core: String) = Emulator(
        id = "retroarch/$core",
        name = "RetroArch ($coreName)",
        apps = RETROARCH_APPS,
        handoff = RomHandoff.RetroArchCore(core),
    )

    // ---- Standalone emulators ----

    private val DUCKSTATION = Emulator(
        id = "duckstation",
        name = "DuckStation",
        apps = listOf(EmulatorApp("com.github.stenzek.duckstation", "com.github.stenzek.duckstation.EmulationActivity")),
        handoff = RomHandoff.UriExtra(key = "bootPath", booleans = mapOf("resumeState" to false)),
    )

    private val NETHERSX2 = Emulator(
        id = "nethersx2",
        name = "NetherSX2",
        apps = listOf("xyz.aethersx2.android", "xyz.aethersx2.tturnip", "xyz.aethersx2.cturnip")
            .map { EmulatorApp(it, "xyz.aethersx2.android.EmulationActivity") },
        handoff = RomHandoff.UriExtra(key = "bootPath", action = Intent.ACTION_MAIN),
    )

    private val ARMSX2 = Emulator(
        id = "armsx2",
        name = "ARMSX2",
        apps = listOf(
            EmulatorApp("com.armsx2", "com.armsx2.MainActivity"),
            EmulatorApp("com.armsx2.nightly", "com.armsx2.MainActivity"),
            EmulatorApp("come.nanodata.armsx2", "com.armsx2.MainActivity"),
        ),
        handoff = RomHandoff.UriData(),
        clearTask = false,
    )

    private val PPSSPP = Emulator(
        id = "ppsspp",
        name = "PPSSPP",
        apps = listOf("org.ppsspp.ppssppgold", "org.ppsspp.ppsspp")
            .map { EmulatorApp(it, "org.ppsspp.ppsspp.PpssppActivity") },
        handoff = RomHandoff.UriData(category = Intent.CATEGORY_DEFAULT),
        clearTask = false,
    )

    private val DOLPHIN = Emulator(
        id = "dolphin",
        name = "Dolphin",
        apps = listOf(EmulatorApp("org.dolphinemu.dolphinemu", "org.dolphinemu.dolphinemu.ui.main.TvMainActivity")),
        handoff = RomHandoff.UriExtra(
            key = "AutoStartFile",
            action = Intent.ACTION_MAIN,
            category = Intent.CATEGORY_LEANBACK_LAUNCHER,
        ),
        clearTask = false,
    )

    private val MELONDS = Emulator(
        id = "melonds",
        name = "melonDS",
        apps = listOf("me.magnum.melonds", "me.magnum.melondualds")
            .map { EmulatorApp(it, "me.magnum.melonds.ui.emulator.EmulatorActivity") },
        handoff = RomHandoff.UriExtra(key = "uri", action = "me.magnum.melonds.LAUNCH_ROM"),
        clearTask = false,
    )

    private val AZAHAR = Emulator(
        id = "azahar",
        name = "Azahar",
        apps = listOf("org.azahar_emu.azahar", "io.github.lime3ds.android")
            .map { EmulatorApp(it, "org.citra.citra_emu.activities.EmulationActivity") },
        handoff = RomHandoff.UriData(action = null),
    )

    private val FLYCAST = Emulator(
        id = "flycast",
        name = "Flycast",
        apps = listOf(EmulatorApp("com.flycast.emulator", "com.flycast.emulator.MainActivity")),
        handoff = RomHandoff.UriData(),
        clearTask = false,
    )

    private val REDREAM = Emulator(
        id = "redream",
        name = "Redream",
        apps = listOf(EmulatorApp("io.recompiled.redream", "io.recompiled.redream.MainActivity")),
        handoff = RomHandoff.UriData(),
        clearTask = false,
    )

    private val EDEN = Emulator(
        id = "eden",
        name = "Eden",
        // Release builds first, then nightlies. "legacy" builds are for older
        // phones. The com.miHoYo.Yuanshen builds are Eden under another
        // name, which gets them the faster GPU settings some phones only
        // give to that game.
        apps = listOf(
            "dev.eden.eden_emulator", "dev.legacy.eden_emulator",
            "dev.eden.eden_emulator.nightly", "dev.legacy.eden_emulator.nightly",
            "com.miHoYo.Yuanshen", "com.miHoYo.Yuanshen.nightly",
        ).map { EmulatorApp(it, "org.yuzu.yuzu_emu.activities.EmulationActivity") },
        // An NFC action looks odd for starting a game, but it's the one ES-DE
        // uses for Eden, so we copy it. The game goes in the intent's data.
        // (Eden grew out of yuzu, which is why its screens live under
        // "org.yuzu.yuzu_emu".)
        handoff = RomHandoff.UriData(action = "android.nfc.action.TECH_DISCOVERED"),
        clearTask = false,
    )

    // Not in ES-DE yet. Its game screen accepts the same intents as Eden's
    // (checked in its manifest on the device), so it's started the same way.
    private val LEMON = Emulator(
        id = "lemon",
        name = "Lemon",
        apps = listOf(EmulatorApp("dev.lemon.lemon_emulator", "dev.lemon.lemon_emu.activities.EmulationActivity")),
        handoff = RomHandoff.UriData(action = "android.nfc.action.TECH_DISCOVERED"),
        clearTask = false,
    )

    private val KENJI_NX = Emulator(
        id = "kenji-nx",
        name = "Kenji-NX",
        apps = listOf(EmulatorApp("org.kenjinx.android", "org.kenjinx.android.MainActivity")),
        handoff = RomHandoff.UriExtra(key = "bootPath", action = "org.kenjinx.android.LAUNCH_GAME"),
        clearTask = false,
    )

    private val M64PLUS_FZ = Emulator(
        id = "m64plus-fz",
        name = "M64Plus FZ",
        apps = listOf("org.mupen64plusae.v3.fzurita.pro", "org.mupen64plusae.v3.fzurita", "org.mupen64plusae.v3.fzurita.amazon")
            .map { EmulatorApp(it, "paulscode.android.mupen64plusae.SplashActivity") },
        handoff = RomHandoff.UriData(),
        clearTask = false,
    )
}
