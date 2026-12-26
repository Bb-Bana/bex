# Bex — Android Media Player & File Manager

Bex is an Android media player and file manager built with Kotlin and Jetpack Compose.

## Features
- Audio and video playback powered by AndroidX Media3
- File browsing and workspace tools
- Downloads, playlists, subtitles, and audio effects
- Android Storage Access Framework and system media picker integration

## Build
Open this project in Android Studio and allow Gradle sync to finish, then run:

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Automated APK
The GitHub Actions workflow in `.github/workflows/android-apk.yml` runs tests and builds a debug APK on pushes to `main` or `master`, and supports manual runs. Download the APK from the workflow run's **Artifacts** section.

## First launch
On the first launch after installation, Bex displays a welcome message: **Bruce loves Shani ❤️**. It is shown once per app installation.

## Requirements
- JDK 21
- Android SDK Platform 37 and Build Tools 37.0.0
