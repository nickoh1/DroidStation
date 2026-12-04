# DroidStation

A console-style game library frontend for Android, built with Kotlin and Jetpack Compose.

DroidStation puts all of your emulated games in one place. You browse your
library with a controller from a "next-gen console" style home screen, then
launch each game straight into the right emulator (RetroArch or a standalone
emulator app).

> **Status:** early development. See the [roadmap](#roadmap).

## Features (planned)

- Console-style home screen with a large background image, a row of game tiles and a focus animation
- Full controller and D-pad navigation, with touch as a fallback
- Library scanning: pick your ROM folders, and platforms are detected automatically from file types
- Launches games into RetroArch cores or standalone emulators, with per-game emulator overrides
- Downloads artwork and metadata for each game (cover, description, genre, release date)
- Favorites, Recently Played and custom collections
- Background music and themes

## Adding your games

Select the **+ Add ROM folder** tile at the end of the row and pick the folder
that holds your games. DroidStation scans it and every subfolder, and rescans
each time the app starts.

The system is detected from the file type when only one system uses it
(`.gba`, `.sfc`, `.n64`...). Shared file types like `.zip`, `.iso`, `.chd` or
`.cue` need a folder named after the system, for example:

```
ROMs/
├── psx/   Neon Drift (USA).cue, Neon Drift (USA) (Track 1).bin
├── snes/  Moss Knight.zip
└── gba/   Ember Crown.gba
```

Track files listed in a `.cue` and discs listed in an `.m3u` are hidden, so
each game shows up once.

Switch games need to be single `.nsp` or `.xci` files (`.nro` for homebrew).
Updates and DLC are hidden: DroidStation spots them by the title id in the
file name (`[0100...800]`) or by an `[UPD]` / `[DLC]` tag. Install those in
the emulator itself. Unpacked games (folders of `.nca` files) aren't listed.

## Playing games

Select a game and press **A** (or tap it again) to start it.

To choose an emulator, press **Y** on a game (or press and hold it). The
picker has two tabs; switch between them with left/right or **L1** / **R1**:

- **This game**: only this game uses your choice. Pick **Same as all ...
  games** to undo it.
- **All ... games**: every game of that system uses it, except games with
  their own choice.

The list shows the installed emulators DroidStation knows, plus **other apps**
that can open files. Those get the game the way a file manager's "Open
with" does, so some of them open their own menu instead of the game.

**Automatic**, the default, uses the first installed emulator on this list:

| System | Emulators, in order |
| --- | --- |
| PS1 | DuckStation, RetroArch (PCSX ReARMed) |
| PS2 | NetherSX2 / AetherSX2, ARMSX2, RetroArch (LRPS2) |
| PSP | PPSSPP, RetroArch (PPSSPP) |
| GameCube, Wii | Dolphin, RetroArch (Dolphin) |
| DS | melonDS, RetroArch (melonDS DS) |
| 3DS | Azahar / Lime3DS, RetroArch (Citra) |
| Dreamcast | Flycast, Redream, RetroArch (Flycast) |
| Switch | Eden, Lemon, Kenji-NX |
| N64 | RetroArch (Mupen64Plus-Next), M64Plus FZ |
| NES, SNES, GB, GBC, GBA | RetroArch (FCEUmm, Snes9x, Gambatte, mGBA) |
| Master System, Genesis, Game Gear, Sega CD | RetroArch (Genesis Plus GX) |
| Saturn, PC Engine, Arcade | RetroArch (YabaSanshiro, Beetle PCE Fast, FinalBurn Neo) |

For RetroArch, download the core first (Main Menu → Load Core → Download a
Core) and give RetroArch storage access. RetroArch is only used for games
on the device's own storage or an SD card, since it needs a real file path.

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | Single Activity, MVVM (ViewModel + repository) |
| Database | Room (SQLite) |
| Storage access | Storage Access Framework (no storage permission needed) |
| Build | Gradle (Kotlin DSL) + version catalog |
| Min Android | 8.0 (API 26) |

## Building

1. Install [Android Studio](https://developer.android.com/studio).
2. Clone this repo and open the folder in Android Studio.
3. Wait for Gradle sync to finish, then press **Run** with a device or emulator connected.

## Roadmap

- [x] Project setup and app theme
- [x] Console-style home screen (sample data)
- [x] Controller / D-pad focus navigation
- [x] ROM folder scanning + local database (Room)
- [x] Launching games in emulators
- [ ] Metadata and artwork scraping
- [ ] Favorites, recents, collections
- [ ] Game details, search, settings
- [ ] Music, themes, polish
- [ ] CI (GitHub Actions) and release APKs

## Disclaimer

DroidStation is an independent fan project. It is not affiliated with, endorsed
by or connected to Sony Interactive Entertainment or any console maker.
"PlayStation" and "PS5" are trademarks of their respective owners. The UI is
*inspired by* modern console dashboards. No proprietary logos, fonts, icons or
sounds are used.

DroidStation does not include any games, ROMs or BIOS files. Use it only with
games you legally own.

## License

[MIT](LICENSE)
