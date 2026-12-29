# APEX

APEX is a native Java Android application. Version 0.3 builds on the v0.1 dashboard and v0.2 Focus Engine with local syllabus, assessments, academic evidence, analytics, and cautious concept mastery.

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

- Home, Plan, and Focus remain available with local Room-backed storage.
- Manage subjects, chapters, topics, and concepts; Physics, Chemistry, and Mathematics are seeded on first run.
- Tasks support priority, subject/chapter, deadlines, estimated duration, daily/weekly/revision/backlog type, completion time, and focus-session association.
- Record assessments with marks, accuracy, duration, date, chapter coverage, mistake categories, and independently evaluated status.
- VERITAS records study and assessment evidence, supports confidence correction, and distinguishes activity from verified results.
- Mastery requires repeated verified results; a completed syllabus checkbox alone never assigns mastery.
- Stats are derived from recorded sessions, syllabus, tests, revisions, mistakes, mastery records, and evidence.
- The Room migration preserves v0.1 tasks and v0.2 data; destructive migration fallback is disabled.
- Focus timer uses wall-clock elapsed time, preserves pause and restart state, and records completed and incomplete sessions locally.
- Focus, Lecture, and Recovery profiles and optional Usage Access interruption monitoring remain available.
- Official YouTube Shorts detection, OCR/handwriting, cloud AI, and automated adaptive scheduling are not implemented.

The CI workflow runs the Android 10 database migration tests on an emulator, in addition to unit tests and the debug APK build.
