# Contributing to Reelvault

Thanks for wanting to help. Reelvault is a small, privacy-first app, and the goal is to keep it that way.

## Ground rules

These are the principles every change should respect:

1. **Privacy first.** No analytics, ads, trackers or accounts. No data leaves the device unless the user explicitly asks for it.
2. **Offline first.** Every feature must work without internet. Anything online must be optional, off by default and clearly labelled.
3. **Keep it light.** Prefer the Android and Jetpack libraries already in use over adding new dependencies.
4. **Never lose user data.** Any database change needs a proper Room migration.

## Reporting bugs and suggesting features

Use the issue templates. For bugs include your Android version, the app version (Settings > About) and steps to reproduce.

## Development setup

See [Build from source](README.md#build-from-source) in the README. A GitHub Actions run on your branch is enough to check that it builds.

## Making a change

1. Fork the repository and create a branch from `main`
2. Make a focused change (one idea per pull request)
3. Make sure `gradle :app:assembleRelease` succeeds
4. Update [CHANGELOG.md](CHANGELOG.md) under **Unreleased**
5. Open a pull request using the template

## Code style

- Kotlin official code style, 4 spaces, no wildcard imports in new code
- Compose: keep composables small, hoist state, pass data and callbacks down
- User-facing text is English
- If you change a Room entity, bump the database version and add a migration in `AppDatabase.kt`; never use destructive migration

## Commit messages

Short, in the imperative: `Add season picker`, `Fix crash when poster is missing`.

## License

By contributing you agree that your contributions are licensed under the [MIT License](LICENSE).
