# Reelvault

**A private, offline-first Android app to keep track of every movie and series you watch.**

No ads. No accounts. No tracking. Your library never leaves your phone.

*From Novyra*

[![Build](https://github.com/Novyra-Dev/reelvault/actions/workflows/build.yml/badge.svg)](https://github.com/Novyra-Dev/reelvault/actions/workflows/build.yml) [![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

English | [العربية](README.ar.md)

---

## Why Reelvault?

If you watch a lot, you lose track: which episode you stopped at, when you saw something, how you rated it. Most tracker apps want an account, show ads, or sell what you watch. Reelvault does one thing: it remembers what you watched, on your phone, privately.

## Features

- **Library** of movies and series, sorted by what you watched most recently
- **Search**, **status filters** (Watching, Completed, Plan, Dropped) and **sorting** (recently watched, top rated, A-Z, newest added)
- **Episode progress** with a progress bar and a one-tap button: **+** adds an episode (and stamps today's date), **tick** marks a movie as watched
- **Seasons**: enter episodes per season (for example `10, 8, 12`) and track progress as `S2 E5`
- **Watch history**: every episode you tick off is logged with its date
- **Rewatching**: start a new run of a finished title; Reelvault counts how many times you finished it
- **Ratings** from 1 to 10, **watched date** picker, and free-text **notes**
- **Posters** chosen from your own photos (stored privately inside the app, no permission needed)
- **Stats**: totals, episodes watched, average rating, activity in the last 30 days, rating distribution, top rated
- **Backup and restore** as a plain JSON file you control
- **Delete all my data** button
- Dark theme, English interface, works fully **offline**

## Privacy

- The app declares **no internet permission**, so it technically cannot send your data anywhere
- No accounts, analytics, advertising or crash-reporting libraries
- Everything is stored in the app's private storage on your device
- Android's automatic cloud backup is turned off for the app on purpose

Read the full [privacy policy](PRIVACY.md).

> **Heads up:** because cloud backup is off, uninstalling the app deletes your library. Use **Settings > Export backup** regularly.

## Install

Reelvault is built as a debug APK by GitHub Actions.

1. Open the [**Actions** tab](https://github.com/Novyra-Dev/reelvault/actions) of this repository
2. Open the latest successful **Build debug APK** run
3. Download the **app-debug** artifact (a zip file) and unzip it
4. Install `app-debug.apk` on your phone (Android may ask you to allow installs from your browser or file manager, and Play Protect may show a warning because the APK is not from the Play Store)

Requires **Android 8.0 (API 26)** or newer.

## Build from source

You need:

- JDK 17
- Android SDK with platform 34
- Gradle 8.7 (the Gradle wrapper is not committed to this repository)

```bash
git clone https://github.com/Novyra-Dev/reelvault.git
cd reelvault
gradle assembleDebug
```

The APK is created at `app/build/outputs/apk/debug/app-debug.apk`.

Want a Gradle wrapper? Run `gradle wrapper --gradle-version 8.7` once and commit the result.

### Building from a phone only

You do not need a computer. Push the project to GitHub (for example from Termux) and let the workflow in [`.github/workflows/build.yml`](.github/workflows/build.yml) build the APK. The workflow installs JDK 17 and Gradle 8.7 and uploads the APK as an artifact.

## Tech stack

| Part | Choice |
| --- | --- |
| Language | Kotlin 1.9.24 |
| UI | Jetpack Compose (BOM 2024.06.00) with Material 3 |
| Database | Room 2.6.1 (with KSP) |
| State | `AndroidViewModel` + Kotlin Flow |
| Build | Android Gradle Plugin 8.5.2, Gradle 8.7, JDK 17 |
| Min / target SDK | 26 / 34 |
| Package | `org.reelvault` |

There is no dependency injection framework, no network library and no image-loading library on purpose. Posters are decoded with the Android framework.

## Project structure

```
reelvault/
├── .github/
│   ├── ISSUE_TEMPLATE/          bug report and feature request forms
│   ├── workflows/build.yml      CI: builds the debug APK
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

Export creates a JSON file like this:

```json
{
  "app": "reelvault",
  "version": 2,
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

Import only adds titles that are not already in your library (same name and type). Poster images are not part of the backup.

## Known limitations

- Debug builds only for now (no signed release builds yet)
- No cloud sync, by design
- Poster images are not included in backups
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
- [ ] Signed release builds and GitHub Releases

## Contributing

Contributions are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md) first. To report a security problem, see [SECURITY.md](SECURITY.md).

## License

Released under the [MIT License](LICENSE).

## Acknowledgements

Built with [Jetpack Compose](https://developer.android.com/jetpack/compose), [Room](https://developer.android.com/training/data-storage/room) and [Material 3](https://m3.material.io/). These AndroidX libraries are licensed under the Apache License 2.0.
