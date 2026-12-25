# WaveSkein

> A directory and player for publicly available radio stations.
> AAC+ friendly. No sign-up. Open data.

[![CI](https://github.com/mdenis-web/wave-skein/actions/workflows/ci.yml/badge.svg)](https://github.com/mdenis-web/wave-skein/actions/workflows/ci.yml)
[![Latest release](https://img.shields.io/github/v/release/mdenis-web/wave-skein)](https://github.com/mdenis-web/wave-skein/releases)
[![License](https://img.shields.io/github/license/mdenis-web/wave-skein)](https://github.com/mdenis-web/wave-skein)

## About

WaveSkein is an Android app for finding and listening to publicly available radio
streams, including AAC+. Podcasts will arrive in version 2.1. Station metadata comes from
the open [Radio Browser](https://www.radio-browser.info/) directory.

**Disclaimer:** the app is not a radio station, a broadcaster or a rights holder of the
audio content. See the
[Terms of Use](https://mdenis-web.github.io/wave-skein/legal/terms-of-use.en) for details.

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

`./gradlew bundleRelease` builds a bundle for the store. To sign it, set these properties in
`~/.gradle/gradle.properties`, never in this repository:

```properties
waveskein.storeFile=C:/keys/waveskein-upload.jks
waveskein.storePassword=...
waveskein.keyAlias=upload
waveskein.keyPassword=...
```

The texts and pictures of the store page are in `fastlane/metadata/android/`.

## License

The source code is licensed under [GPL-3.0](LICENSE). The license does not cover the WaveSkein
name and logo: use a different name and icon for your own versions of the app.
