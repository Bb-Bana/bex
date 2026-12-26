# Bex

Bex is an Android media player and local file studio built with Kotlin and Jetpack Compose.

## Included

- Local audio and video playback with a playback queue, speed controls, repeat, shuffle, resume position and picture-in-picture support.
- Subtitle loading and synchronization controls, plus audio effects where the device supports them.
- File manager with Android Storage Access Framework folder mounting, workspace folders, search, sorting, favorites, multi-select, copy/move, recycle bin, text editing, ZIP inspection/extraction and file checksums.
- Downloads queue with direct HTTP/HTTPS downloads, Internet Archive catalog search and podcast RSS feed parsing.
- Storage overview, duplicate-file scan and playback bookmarks.
- First-launch welcome dialog displaying **“Bruce loves Shani ❤️”**.

## Build on GitHub Actions

The workflow in `.github/workflows/android-apk.yml` installs JDK 21, Android SDK API 37 and Gradle 9.3.1, then runs unit tests and assembles a debug APK. The APK is uploaded as the `Bex-debug-apk` workflow artifact when the build succeeds.

To run it manually, open the repository's **Actions** tab, select **Android APK Build**, and choose **Run workflow**.

## Local build

The project uses Gradle Kotlin DSL. From a machine with JDK 21 and Android SDK API 37 installed, run:

```bash
gradle testDebugUnitTest
gradle assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`.

## Package

- Application ID: `com.aistudio.bex.kxvwqz`
- Minimum Android version: API 24 (Android 7.0)
- Target Android version: API 37
