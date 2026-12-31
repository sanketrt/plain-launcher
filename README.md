# Plain

A clean, text-only Android launcher. Type to open apps. No ads and no internet permission.

Works on any phone with Android 12 or newer.

## Install

Download the APK from the [latest release](https://github.com/sanketrt/plain-launcher/releases/latest), open it on your phone, then choose Plain as your home app. To update, install the newer APK over the old one.

## Build

```
./build.sh
```

Runs the tests and writes `build/plain.apk`. It needs JDK 21 and the Android SDK; the default paths are at the top of the script. There is no Gradle.

## Release

1. List what changed under **Unreleased** in `CHANGELOG.md`.
2. Commit your changes.
3. Run `./release.sh patch` for fixes, `minor` for features or `major` for big changes.

This raises the version, builds, commits, tags, saves the APK in `releases/` and publishes it on GitHub. If only the publishing step fails, run `./publish.sh` again.

## Signing key

The key is in `~/.config/plain-launcher`, outside this repo. Back it up: updates only install if they are signed with the same key.

## Code

| File | What it does |
|---|---|
| `HomeActivity` | Home screen, search, pause and focus |
| `SettingsActivity` | Settings |
| `Apps`, `Match` | App list and search ranking |
| `Slots` | Which app sits in which home slot |
| `Prefs` | Saved settings |
| `WallpaperActivity`, `Art` | Wallpaper picker and built-in designs |
| `ClockStyles`, `ClockText` | Clock styles and date formats |
| `Palette`, `Effects` | Colours, text effects and motion |
| `Usage`, `Tally` | Screen time |
| `Ui`, `SwipeLayout` | Styling and gestures |

## Licence

MIT. See [LICENSE](LICENSE).
