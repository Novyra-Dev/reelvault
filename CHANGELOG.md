# Changelog

All notable changes to this project are documented here. The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses [Semantic Versioning](https://semver.org/).

## [Unreleased]

## [0.12.0] - 2027-01-01

### Added
- New home screen: greeting, Continue watching, Your lists, Browse and a floating bar.
- "Tonight" button: a random pick from Plan / Backlog, with a type filter.
- "Your 2026" summary card in Stats, which can be shared as a picture.
- Themes: Dark, Light, AMOLED black and Blue glass.

### Changed
- Backups are now zip files that include posters. Older JSON backups can still be imported.
- Smoother scrolling, the scroll position is remembered, and search stays on top in the library.
- CSV export includes your lists.
- CI runs the unit tests.

### Fixed
- "Delete all my data" also removes the shared summary picture.
- A unit test that no longer matched the season progress rule.

## [0.11.0 and earlier]

### Changed
- Title cards: softer corners, poster shadow, more spacing, and a thin progress bar when the total is known.

### Fixed
- Watched count above the total number of episodes in the seasons no longer shows a wrong season and episode; it shows the plain count.

### Added
- Long-press the + button: books get ten pages at once; other titles open for editing. A tap still adds one step.
- Your own lists (for example "family" or "travel") on each title, set in the editor, with filter chips in the list. Database version 5 adds the column.
- Books and novels: progress is pages read out of total pages. Status words: Reading, Finished, To read, Dropped. The + button adds one page. Stats show books finished and pages read. No database change needed.
- Games: status words suit games (Playing, Finished, Backlog, Dropped), with hours played and platform fields. Stats show games and hours played.
- Database version 4 adds the hours and platform columns (migration from 3 keeps your data).
- Anime and Game types. Anime works like a series (episodes and seasons). A game is tracked as finished or not, with no episode controls.

### Fixed
- Poster photos taken on a phone are now shown upright (the camera's rotation is applied when the poster is saved).
- CSV export: names and notes that start with = + - @ are stored as plain text, so spreadsheets do not run them as formulas.

### Changed
- Signed release APK published to GitHub Releases with a fixed key; builds install over old ones.

### Added
- README (English and Arabic), license, privacy policy, contributing guide, code of conduct, security policy, issue and pull request templates

### Changed
- CI also runs on pull requests

## [0.6.0] - 2026-12-09

### Added
- Home: filter by type (Series / Movies) and by minimum rating (5+, 7+, 8+)
- Home: search also looks in notes
- Stats: a bar chart of titles you watched in each of the last 12 months

### Changed
- Version code 8

## [0.5.2] - 2026-12-09

### Changed
- Kotlin 2.0.21 with the Compose compiler plugin, Compose BOM 2024.10.01, AndroidX core 1.15.0, activity-compose 1.9.3, lifecycle 2.8.7
- Target and compile SDK 35 (Android 15), as required for Play Store updates
- Version code 7


## [0.5.0] - 2026-12-06

### Added
- Watch history: every episode you tick off is logged with its date
- Rewatching: "Watch again" starts a new run and a counter tracks how many times a title was finished
- Seasons: enter episodes per season and track progress as `S2 E5`
- Posters picked from your own photos, stored privately in the app
- Backup now includes seasons, rewatch count and history

### Changed
- Database upgraded to version 2 with a migration that keeps existing data

## [0.4.0] - 2026-12-06

### Added
- Settings screen: backup, "Delete all my data", about section, "From Novyra"

## [0.3.0] - 2026-12-06

### Added
- Bottom navigation (Library, Stats, Settings)
- Sorting: recently watched, top rated, A-Z, newest added
- Stats screen
- JSON export and import

## [0.2.0] - 2026-12-06

### Added
- Local Room database
- Library screen with search and status filters
- Add / edit screen: type, status, episodes, rating, watched date, notes
- One-tap "+1 episode" and "mark as watched"
- Dark theme with gold accent and a launcher icon
- Renamed the project to Reelvault

## [0.1.0] - 2026-12-06

### Added
- Initial project skeleton and GitHub Actions workflow that builds the debug APK

[Unreleased]: https://github.com/Novyra-Dev/reelvault/compare/main...HEAD
