# Daymark 🌱

**A thoughtful habit tracker for Android. Beautiful by design, useful every day.**

Daymark is an Android-first habit tracker built with Kotlin, Jetpack Compose and Material 3. The foundation prototype includes a botanical visual identity, daily dashboard, sample habit interactions, calendar/insights previews and light/dark appearance.

> Status: 0.1.0 foundation prototype. Habit data is currently in-memory and resets after process death. Room persistence, real schedules, notifications, Glance widgets and Google Drive integration are planned, not yet shipped.

## Principles
- Material 3 Expressive first.
- Offline-first core experience.
- Progress without guilt.
- Useful interactive widgets.
- Optional Google login and Drive backup.

## Stack
- Kotlin 2.3.0
- Android Gradle Plugin 8.13.0 / Gradle 8.13
- Compose BOM 2026.09.00
- Material 3 1.4.0 stable
- Min API 26 / compile and target API 36

## Build
Open the project in Android Studio with JDK 17 and Android SDK 36. Select Gradle 8.13. A GitHub Actions workflow is configured for every push, pull request and manual dispatch. It runs unit tests, assembles the debug APK and uploads the APK artifact for 14 days.

## Docs
- ROADMAP.md
- docs/ARCHITECTURE.md
- docs/DESIGN_SYSTEM.md
- docs/WIDGETS.md
- docs/GETTING_STARTED.md

No open-source license has been selected yet. All rights reserved until one is added.
