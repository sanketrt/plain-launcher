# Plain

A clean, text-only Android launcher. Type to open apps. No ads and no internet permission.

Works on any phone with Android 12 or newer.

## Screenshots

On a phone, with the dots clock, Forest palette, gradient text and the Moon wallpaper:

<img src="docs/phone.png" width="240" alt="Home screen with a dot matrix clock, date, a note and 16 apps in two columns">

Some other looks. These are previews drawn with the app's own wallpapers and colours, not screenshots, so fonts and spacing differ slightly on a phone.

| Stacked clock, glow | Time in words, Paper | Analogue, Ridges | Day progress, Stars | Search |
|---|---|---|---|---|
| <img src="docs/stacked.png" width="180" alt="Hours over minutes in amber on a dark orange glow"> | <img src="docs/words.png" width="180" alt="The time written as twenty to ten on a cream background"> | <img src="docs/analogue.png" width="180" alt="Thin analogue clock over layered blue hills"> | <img src="docs/progress.png" width="180" alt="Monospace clock with a progress bar over stars"> | <img src="docs/search.png" width="180" alt="Typing ma lists Mail, Maps, Magnifier, Gmail and Messages"> |

The 12 built-in wallpapers:

![Graphite, Midnight, Dusk, Ember, Moss, Moon, Eclipse, Stars, Ridges, Dunes, Contours and Waves](docs/wallpapers.png)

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
| `LockAdmin` | Double tap to lock |
| `Palette`, `Effects` | Colours, text effects and motion |
| `Usage`, `Tally` | Screen time |
| `Ui`, `SwipeLayout` | Styling and gestures |

## Licence

MIT. See [LICENSE](LICENSE).
