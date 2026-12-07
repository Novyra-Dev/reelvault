# Changelog

All notable changes to this project are documented here. The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Changed
- Signed release APK published to GitHub Releases with a fixed key; builds install over old ones.

### Added
- README (English and Arabic), license, privacy policy, contributing guide, code of conduct, security policy, issue and pull request templates

### Changed
- CI also runs on pull requests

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
