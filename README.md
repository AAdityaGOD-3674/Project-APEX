# APEX

APEX is a native Java Android application. Version 0.2 preserves the v0.1 dark interface and local task dashboard while adding a persistent Focus Engine and a shared Room data foundation.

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

## Version 0.2 scope

- Home and Plan remain functional with Room-backed local task storage.
- Focus timer uses wall-clock elapsed time, preserves pause and restart state, and records completed and incomplete sessions locally.
- Focus, Lecture, and Recovery profiles are available.
- Optional Usage Access monitoring records foreground-app interruptions and provides a safe blocking interface and manual pause override.
- Emergency calling, system settings and essential system functions are not intentionally blocked.
- Short detection inside the official YouTube app is not claimed or implemented; only foreground-app interruption detection is available.
- Adaptive scheduling, academic evidence capture, and cloud AI remain future milestones.
