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
- [ ] Launching games in emulators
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
