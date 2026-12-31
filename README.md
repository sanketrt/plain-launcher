# Plain

A clean, text-only Android launcher. Type to open apps. No ads and no internet permission.

Works on any phone with Android 12 or newer.

## Build

```
./build.sh
```

Runs the tests and writes `build/plain.apk`. It needs JDK 21 and the Android SDK; the default paths are at the top of the script. There is no Gradle.

## Release

1. List what changed under **Unreleased** in `CHANGELOG.md`.
2. Commit your changes.
3. Run `./release.sh patch` for fixes, `minor` for features or `major` for big changes.

This raises the version, builds, commits, tags and saves the APK in `releases/`. Install it over the old version to keep your settings.

## Signing key

The key is in `~/.config/plain-launcher`, outside this repo. Back it up: updates only install if they are signed with the same key.

## Code

| File | What it does |
|---|---|
| `HomeActivity` | Home screen, search, pause and focus |
| `SettingsActivity` | Settings |
| `Apps`, `Match` | App list and search ranking |
| `Prefs` | Saved settings |
| `WallpaperActivity`, `Art` | Wallpaper picker and built-in designs |
| `Usage`, `Tally` | Screen time |
| `Ui`, `SwipeLayout` | Styling and gestures |
