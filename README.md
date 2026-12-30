# WaveSkein

> A directory and player for publicly available radio stations.
> AAC+ friendly. No sign-up. Open data.

[![CI](https://github.com/mdenis-web/wave-skein/actions/workflows/ci.yml/badge.svg)](https://github.com/mdenis-web/wave-skein/actions/workflows/ci.yml)
[![Latest release](https://img.shields.io/github/v/release/mdenis-web/wave-skein)](https://github.com/mdenis-web/wave-skein/releases)
[![License](https://img.shields.io/github/license/mdenis-web/wave-skein)](https://github.com/mdenis-web/wave-skein)

## About

WaveSkein is an Android app for finding and listening to publicly available radio
streams, including AAC+. Station metadata comes from
the open [Radio Browser](https://www.radio-browser.info/) directory.

**Disclaimer:** the app is not a radio station, a broadcaster or a rights holder of the
audio content. See the
[Terms of Use](https://mdenis-web.github.io/wave-skein/legal/terms-of-use.en) for details.

## Download

Get the APK from [Releases](https://github.com/mdenis-web/wave-skein/releases). It works on Android 8.0
and newer. **12+. Under 18 with parental consent.**

1. Open the downloaded file on the phone.
2. Allow the browser or the file manager to install apps when Android asks.
3. To update, install a newer APK over the old one: favorites and settings stay.

The app is not in Google Play yet and does not update itself. To hear about new versions, choose
**Watch → Custom → Releases** on GitHub.

## Screenshots

| Catalog | Player | Dark theme |
|---|---|---|
| ![Catalog](fastlane/metadata/android/en-US/images/phoneScreenshots/1_catalog.png) | ![Player](fastlane/metadata/android/en-US/images/phoneScreenshots/2_player.png) | ![Favorites in the dark theme](fastlane/metadata/android/en-US/images/phoneScreenshots/4_favorites.png) |

The stations in the pictures are made up.

## Tech stack

- Kotlin, Jetpack Compose (Material 3)
- MVVM + Clean Architecture
- Media3 / ExoPlayer (background playback, MediaSession)
- Room, DataStore
- Retrofit + OkHttp + kotlinx.serialization
- Hilt
- Coil
- Detekt, ktlint, JUnit, Compose Test

## Requirements

- Android Studio with support for Android Gradle Plugin 9.5
- JDK: Gradle downloads the version it needs (toolchain 25)
- Android SDK 37
- Android 8.0 or newer (minSdk 26)

## Build

```bash
./gradlew assembleDebug
./gradlew installDebug
```

A release is signed with a key outside this repository. Describe it in `~/.gradle/gradle.properties`:

```properties
waveskein.storeFile=C:/keys/waveskein.jks
waveskein.keyAlias=waveskein
```

Do not write the password there: the file is not encrypted.

`powershell -ExecutionPolicy Bypass -File scripts/build-release.ps1` asks for the password of the key,
builds the APK for GitHub Releases and checks its signature. Keep the `mapping.txt` it puts next to the APK:
the `retrace` tool needs it to show the lines of code in a crash report. `./gradlew bundleRelease` builds a bundle for a store;
it is signed only when Gradle also gets the `waveskein.storePassword` property.

The texts and pictures of the store page are in `fastlane/metadata/android/`.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Report security problems as described in [SECURITY.md](SECURITY.md).

## License

The source code is licensed under [GPL-3.0](LICENSE). The license does not cover the WaveSkein
name and logo: use a different name and icon for your own versions of the app.

The voices of the connection alert do not belong to real people. They were made with
[Qwen3-TTS](https://github.com/QwenLM/Qwen3-TTS), a speech model under the Apache 2.0 license.
