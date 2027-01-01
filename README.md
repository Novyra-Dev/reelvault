# Reelvault

**A private, offline-first Android app to keep track of every movie, series, anime and game you watch or play.**

No ads. No accounts. No tracking. Your library never leaves your phone.

*From Novyra*

[![Build](https://github.com/Novyra-Dev/reelvault/actions/workflows/build.yml/badge.svg)](https://github.com/Novyra-Dev/reelvault/actions/workflows/build.yml) [![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)


---

## Why Reelvault?

If you watch a lot, you lose track: which episode you stopped at, when you saw something, how you rated it. Most tracker apps want an account, show ads, or sell what you watch. Reelvault does one thing: it remembers what you watched, on your phone, privately.

## Features

- **Types**: Series, Anime (tracked by episodes and seasons like a series), Movie and Game (Playing, Finished, Backlog, with hours played and platform), Book (pages read out of total pages, + adds one page)
- **Lists**: give a title one or more of your own lists (for example "family" or "travel") and filter the library by them
- **Library** of movies and series, sorted by what you watched most recently
- **Search**, **status filters** (Watching, Completed, Plan, Dropped) and **sorting** (recently watched, top rated, A-Z, newest added)
- **Episode progress** with a progress bar and a one-tap button: **+** adds an episode (and stamps today's date), **tick** marks a movie as watched
- **Seasons**: enter episodes per season (for example `10, 8, 12`) and track progress as `S2 E5`
- **Watch history**: every episode you tick off is logged with its date
- **Rewatching**: start a new run of a finished title; Reelvault counts how many times you finished it
- **Ratings** from 1 to 10, **watched date** picker, and free-text **notes**
- **Posters** chosen from your own photos (stored privately inside the app, no permission needed)
- **Stats**: totals, episodes watched, average rating, activity in the last 30 days, rating distribution, top rated
- **Backup and restore** as a zip file (library and posters) you control
- **Delete all my data** button
- **Home screen** with Continue watching, your lists and quick browsing
- **Tonight**: a random pick from your plan or backlog
- **Your 2026** summary you can share as a picture
- **Themes**: Dark, Light, AMOLED black and Blue glass
- English interface, works fully **offline**

## Privacy

- The app declares **no internet permission**, so it technically cannot send your data anywhere
- No accounts, analytics, advertising or crash-reporting libraries
- Everything is stored in the app's private storage on your device
- Android's automatic cloud backup is turned off for the app on purpose

Read the full [privacy policy](PRIVACY.md).

> **Heads up:** because cloud backup is off, uninstalling the app deletes your library. Use **Settings > Export backup** regularly.

## Download

[![Latest release](https://img.shields.io/github/v/release/Novyra-Dev/reelvault?label=latest%20APK&logo=android&color=3DDC84)](https://github.com/Novyra-Dev/reelvault/releases/latest)

- **If a release exists** (the badge above shows a version): download [`reelvault.apk`](https://github.com/Novyra-Dev/reelvault/releases/latest/download/reelvault.apk) from the [latest release](https://github.com/Novyra-Dev/reelvault/releases/latest) and open it.
- **If there is no release yet**: open the [Actions](https://github.com/Novyra-Dev/reelvault/actions/workflows/build.yml) tab, open the latest successful run, and download the `reelvault-apk` artifact (a zip that contains `reelvault.apk`). Unzip it and open the APK.

Requires **Android 8.0 (API 26)** or newer. Android may ask you to allow installing from your browser or file manager.

**Updating:** every build is signed with the same key, so a new APK installs over the old one as an update. Your data stays. Do not uninstall first. (An APK built before the key was fixed was signed with a different key. Remove that one once, then future updates install normally.)

## Build from source

Push to GitHub. The workflow in `.github/workflows/build.yml` installs JDK 17 and Gradle 8.9, runs the checks, builds a signed APK, uploads it as the `reelvault-apk` artifact and publishes it to the GitHub Release `v<versionName>`.

To build locally you need JDK 17, the Android SDK (platform 34) and Gradle 8.9 (there is no Gradle wrapper in the repo): `gradle :app:assembleRelease`. The APK is created in `app/build/outputs/apk/release/`.

**Signing:** the private key is not in the repository. Add these repository secrets (Settings > Secrets and variables > Actions): `KEYSTORE_B64` (the keystore as base64), `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`. Use the same key in every build and never change it once people have installed the app. Without the secrets the build still works, but it is signed with a temporary debug key and no release is published.

## Tech stack

| Part | Choice |
| --- | --- |
| Language | Kotlin 2.0.21 |
| UI | Jetpack Compose (BOM 2024.10.01) with Material 3 |
| Database | Room 2.6.1 (with KSP) |
| State | `AndroidViewModel` + Kotlin Flow |
| Build | Android Gradle Plugin 8.5.2, Gradle 8.9, JDK 17 |
| Min / target SDK | 26 / 35 |
| Package | `org.reelvault` |

There is no dependency injection framework, no network library and no image-loading library on purpose. Posters are decoded with the Android framework.

## Project structure

```
reelvault/
├── .github/
│   ├── ISSUE_TEMPLATE/          bug report and feature request forms
│   ├── workflows/build.yml      CI: builds a signed APK and publishes the GitHub Release
│   └── PULL_REQUEST_TEMPLATE.md
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/org/reelvault/
│   │   ├── MainActivity.kt
│   │   ├── MainViewModel.kt     save, delete, quick-watch, rewatch, export/import
│   │   ├── data/
│   │   │   ├── Title.kt         entity + helpers for seasons and progress text
│   │   │   ├── WatchLog.kt      watch history entity
│   │   │   ├── TitleDao.kt
│   │   │   ├── AppDatabase.kt   Room database and migrations
│   │   │   └── Posters.kt       poster file handling
│   │   └── ui/
│   │       ├── App.kt           navigation, library screen, title cards
│   │       ├── Editor.kt        add / edit screen
│   │       ├── Stats.kt
│   │       ├── Settings.kt      backup, delete all data, about
│   │       ├── PosterImage.kt
│   │       ├── Dates.kt
│   │       └── Theme.kt
│   └── res/                     theme, launcher icon
├── secrets      fixed signing key (updates install over old versions)
├── build.gradle.kts, settings.gradle.kts, gradle.properties
└── CHANGELOG.md, CONTRIBUTING.md, CODE_OF_CONDUCT.md, LICENSE, PRIVACY.md, SECURITY.md
```

## Data model

**`titles`**

| Column | Meaning |
| --- | --- |
| `id` | Primary key |
| `name` | Title |
| `type` | `MOVIE` or `SERIES` |
| `totalEpisodes` | Total episodes (0 = unknown; 1 for movies) |
| `watchedEpisodes` | Episodes watched in the current run |
| `rating` | 0 (not rated) to 10 |
| `status` | `WATCHING`, `COMPLETED`, `PLAN` or `DROPPED` |
| `lastWatchedAt` | Last watched date (epoch milliseconds, 0 = not set) |
| `notes` | Free text |
| `addedAt` | When it was added |
| `seasonEpisodes` | Comma-separated episodes per season, for example `10,8,12` |
| `posterPath` | Path of the poster image in private storage |
| `timesWatched` | How many times it was finished |

**`watch_log`**: `id`, `titleId`, `watchedAt`, `label` (for example `S2 E5`).

Database upgrades use real Room migrations, so updating the app keeps your library.

## Backup format

Export creates a zip file. Its `backup.json` looks like this:

```json
{
  "app": "reelvault",
  "version": 3,
  "titles": [
    {
      "name": "Example Show",
      "type": "SERIES",
      "totalEpisodes": 30,
      "watchedEpisodes": 15,
      "rating": 8,
      "status": "WATCHING",
      "lastWatchedAt": 1765000000000,
      "notes": "",
      "addedAt": 1764000000000,
      "seasonEpisodes": "10,8,12",
      "timesWatched": 0,
      "history": [
        { "watchedAt": 1765000000000, "label": "S2 E5" }
      ]
    }
  ]
}
```

Import only adds titles that are not already in your library (same name and type). The backup is a zip holding `backup.json` and the posters. Older JSON backups can still be imported.

## Known limitations

- No cloud sync, by design
- English interface only
- No automated tests yet; the CI job currently checks that the project builds

## Roadmap

- [x] Library, progress, ratings, dates, notes
- [x] Seasons, watch history, rewatch counter
- [x] Posters from your own photos
- [x] Stats, JSON backup and restore
- [ ] Optional metadata lookup from an online API (off by default, you bring your own API key)
- [ ] App lock (fingerprint or PIN)
- [ ] Tags and streaming platforms with filters
- [x] Signed release builds and GitHub Releases

## Contributing

Contributions are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md) first. To report a security problem, see [SECURITY.md](SECURITY.md).

## License

Released under the [MIT License](LICENSE).

## Acknowledgements

Built with [Jetpack Compose](https://developer.android.com/jetpack/compose), [Room](https://developer.android.com/training/data-storage/room) and [Material 3](https://m3.material.io/). These AndroidX libraries are licensed under the Apache License 2.0.
