# APEX

APEX is a native Java Android application. Version 0.1 establishes the dark interface, five-destination navigation, and local academic task storage.

## Build

The GitHub Actions **Android build** workflow builds the debug APK on pushes, pull requests, or manual dispatch. The workflow uses the hosted Android SDK, Gradle 8.9, and Java 17, then publishes `apex-debug-apk` as a downloadable workflow artifact.

To build locally with Android SDK Platform 35 installed:

```sh
gradle --no-daemon assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Install on the Lenovo tablet

Download `app-debug.apk` from the successful **Android build** workflow's Artifacts section. Transfer it to the TB-X306X, open the APK, and approve installation from that source if Android prompts. Alternatively, with USB debugging enabled and Android Platform Tools installed:

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The application supports Android 10 (API 29) and later.

## Version 0.1 scope

- Home dashboard with an editable daily study target and an honest indication that focus time is not tracked yet.
- Plan page with locally stored tasks, optional due dates, completion, and removal.
- Functional HOME, PLAN, FOCUS, AI, and STATS navigation.
- SQLite storage for tasks and SharedPreferences for the daily target.

Focus tracking, adaptive scheduling, academic evidence analysis, and cloud AI are not implemented in this milestone.
