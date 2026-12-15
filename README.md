# SA Solitaire

**Ad-free, tracker-free, offline Klondike Solitaire for Android** with a real-time solvability checker and large-print high-contrast cards.

Canonical repository: **https://github.com/jollyassjerk/SASolitaire**

## Features

- **Real-Time Solvability Checker:** Checks whether your initial deal and current board state still have a winning path.
- **Winnable Only Mode:** Optionally guarantee every fresh hand is solvable.
- **Draw 1 & Draw 3:** Wide fanned Draw 3 waste pile with stacked corner rank and suit pips so every card behind is easy to read.
- **Large-Print High-Contrast Cards:** Bold numbers, large single center suit symbols, and generous tableau spacing.
- **Zero Ads, Zero Trackers, Zero Permissions:** Runs 100% offline.

## Install

- **GitHub Releases:** Download `SA-Solitaire-v*.apk` from [Releases](https://github.com/jollyassjerk/SASolitaire/releases).
- **Obtainium:** Add `https://github.com/jollyassjerk/SASolitaire` in [Obtainium](https://obtainium.imranr.dev/) for automatic APK updates directly from GitHub Releases.
- **F-Droid / IzzyOnDroid:** Store metadata lives in `fastlane/metadata/android/en-US/` and `dependenciesInfo.includeInApk = false` is enabled for clean FOSS builds.

## Building from Source

```bash
./gradlew :app:assembleRelease
```

## License

Released into the public domain under [The Unlicense](LICENSE) (`Unlicense`).
