# WaveSkein

> Каталог и плеер публично доступных радиостанций.
> AAC+ friendly. Без регистрации. Открытые данные.

[![CI](https://github.com/mdenis-web/wave-skein/actions/workflows/ci.yml/badge.svg)](https://github.com/mdenis-web/wave-skein/actions/workflows/ci.yml)
[![Latest release](https://img.shields.io/github/v/release/mdenis-web/wave-skein)](https://github.com/mdenis-web/wave-skein/releases)
[![License](https://img.shields.io/github/license/mdenis-web/wave-skein)](https://github.com/mdenis-web/wave-skein)

## Что это

WaveSkein — Android-приложение для поиска и прослушивания публично доступных
радиопотоков (включая AAC+). Подкасты появятся в версии 2.1. Метаданные станций берутся из
открытого каталога [Radio Browser](https://www.radio-browser.info/).

**Дисклеймер:** приложение не является радиостанцией, вещателем или
правообладателем аудиоконтента. Подробнее — в [DISCLAIMER.md](DISCLAIMER.md).

## Скриншоты

| Lite Wave | Dark Wave | Neon Wave |
|---|---|---|
| ![light](docs/screenshots/light.png) | ![dark](docs/screenshots/dark.png) | ![neon](docs/screenshots/neon.png) |

## Стек

- Kotlin, Jetpack Compose (Material 3)
- MVVM + Clean Architecture
- Media3 / ExoPlayer (фоновое воспроизведение, MediaSession)
- Room, DataStore
- Retrofit + OkHttp + kotlinx.serialization
- Hilt
- Coil
- Detekt, ktlint, JUnit, Compose Test

## Требования

- Android Studio с поддержкой Android Gradle Plugin 9.5
- JDK: нужную версию Gradle загружает сам (toolchain 25)
- Android SDK 37
- Android 8.0 и новее (minSdk 26)

## Сборка

```bash
./gradlew assembleDebug
./gradlew installDebug
```

## Лицензия

Исходный код распространяется по лицензии [GPL-3.0](LICENSE). Название WaveSkein и логотип
лицензия на код не передаёт: для своих версий приложения используйте другое имя и значок.
