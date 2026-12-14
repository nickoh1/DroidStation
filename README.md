# DroidStation

A console-style game library frontend for Android, built with Kotlin and Jetpack Compose.

DroidStation puts all of your emulated games in one place. You browse your
library with a controller from a "next-gen console" style home screen, then
launch each game straight into the right emulator (RetroArch or a standalone
emulator app).

> **Status:** every feature on the [roadmap](#roadmap) is done. Get the latest APK from [Releases](https://github.com/nickoh1/DroidStation/releases).

## Features

- Console-style home screen with a large background image, a row of game tiles and a focus animation
- Full controller and D-pad navigation, with touch as a fallback
- Library scanning: pick your ROM folders, and platforms are detected automatically from file types
- Launches games into RetroArch cores or standalone emulators, with per-game emulator overrides
- Downloads box art and screenshots for each game
- Favorites, Recently Played and a tab for each system
- Search by name, and settings for your ROM folders

## Download

Get the APK from the [Releases](https://github.com/nickoh1/DroidStation/releases)
page and open it on your device to install it (allow installing from that
app when Android asks). New versions install over the old one and keep
your library.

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

## Browsing

The top bar has tabs; press **L2** / **R2** (or tap a tab) to switch. They
wrap around, so R2 on the last tab goes back to the first.

- **Games**: everything, with the **+ Add ROM folder** tile at the end.
- **Recent**: the last 10 games you started, newest first.
- **Favorites**: press **X** on a game (or tap the star next to its name) to
  add it or take it out again. Favorites get a gold star on their tile.
- **One tab per system** (PS2, Switch...), for each system you have games for.

Each tab remembers the game you left it on.

## Search

Press **Select** (or tap the magnifier at the top right) and type part of a
game's name. Results come from the whole library as you type. Words can be
in any order and each word only needs to start a word of the title, so
`mar ka` finds *Mario Kart 8*. Case and accents don't matter.

Press **A**, **Down** or the keyboard's search key to go to the results.
**Select** or **Up** goes back to typing, and **B** closes the search.

## Settings

Press **Start** (or tap the gear at the top right) to open **Settings**:

- **ROM folders**: the folders you added. **Add folder** adds another,
  **Rescan** picks up games copied over while the app was open, and
  **Remove** (press it twice) takes a folder's games out of the library.
  The files themselves stay where they are.
- **Artwork**: see below.

## Artwork

Open **Settings** and choose **Download artwork**. DroidStation downloads box art for the tiles and
a screenshot for the home screen background, for every game that doesn't
have box art yet. No account or key is needed.

The pictures come from [libretro-thumbnails](https://github.com/libretro-thumbnails),
the collection RetroArch uses. They're found by the game's standard name, so
files named like `Game Title (USA).chd` work best; other names are matched to
the closest version of the same game.

Switch games get their eShop icon and key art from
[titledb](https://github.com/blawar/titledb). They're found by the title id
in the file name (`[0100F2C0115B6000]`), or else by the game's name. titledb
is one big list (about 90 MB, less over the network since it's compressed),
read while it downloads and not stored, so only download Switch art on Wi-Fi.

Arcade games aren't covered yet. Games that weren't found are tried again
the next time you download.

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | Single Activity, MVVM (ViewModel + repository) |
| Database | Room (SQLite) |
| Images | Coil |
| Storage access | Storage Access Framework (no storage permission needed) |
| Build | Gradle (Kotlin DSL) + version catalog |
| Min Android | 8.0 (API 26) |

## Building

1. Install [Android Studio](https://developer.android.com/studio).
2. Clone this repo and open the folder in Android Studio.
3. Wait for Gradle sync to finish, then press **Run** with a device or emulator connected.

Every push to `main` is built and tested by GitHub Actions; the debug APK
is kept for a week under the run's **Artifacts**. Pushing a version tag
(`git tag v0.2.0 && git push origin v0.2.0`) builds a signed APK and
publishes it as a release; see `.github/workflows/release.yml` for the
signing secrets it needs.

## Roadmap

- [x] Project setup and app theme
- [x] Console-style home screen (sample data)
- [x] Controller / D-pad focus navigation
- [x] ROM folder scanning + local database (Room)
- [x] Launching games in emulators
- [x] Artwork (box art and screenshots)
- [x] Favorites, recents, collections
- [x] Search, settings
- [x] CI (GitHub Actions) and release APKs

## License

[MIT](LICENSE)
