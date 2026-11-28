# TypeThen

TypeThen is a search-first Android launcher for opening apps with intention. The home screen starts with an empty search field. Type a few letters to see matching apps, then tap one to open it.

## Features

- Bottom-aligned search with ranked results. Long-press a result to open app info, manage notifications, or uninstall the app when Android allows it.
- Light, dark, and system theme modes with five palettes, including a monochrome option.
- Plain, Geometry, and Topography backgrounds. Geometry can drift, rotate, and respond to device tilt.
- An optional typing animation that shows device details in the empty search field.
- Interface available in English and Russian.

TypeThen is built with Kotlin, Jetpack Compose, and Material 3 Expressive. It runs on Android 15 (API 35) or newer.

## Build and set up

Install JDK 21 and Android SDK Platform 37. Open the project in Android Studio, or set `ANDROID_HOME` to your Android SDK directory before building from the command line.

```sh
./gradlew :app:assembleDebug
```

On Windows, use `gradlew.bat` in place of `./gradlew`.

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. After installing it, open TypeThen and tap **Set as default launcher**, or choose TypeThen as the default Home app in Android settings.

## Checks

Run the unit tests and Android lint with the Gradle wrapper.

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug
```
