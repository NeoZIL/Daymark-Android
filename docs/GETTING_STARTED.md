# Getting Started

## Requirements
- Android Studio with Kotlin and Compose support.
- JDK 17.
- Android SDK Platform 37.
- Android Build Tools 37.0.0.
- Gradle 9.6.0.

## Open the project
1. Clone the repository.
2. Open the project root in Android Studio.
3. Configure the Gradle JDK to JDK 17.
4. Use Gradle 9.6.0 when prompted.
5. Install Android SDK Platform 37 and Build Tools 37.0.0 if requested.
6. Sync and run the `app` configuration.

## Current prototype boundaries
The dashboard's sample habit state is stored in Compose memory. It resets after process death. Persistent Room storage, real scheduling and streak calculations, real completion history, notifications, Glance widgets, Google authentication and Drive backup are subsequent milestones.

The calendar and insights screens are visual previews. They must not be interpreted as real historical analytics until persistence and tracking are implemented.

## Continuous integration
`.github/workflows/android-ci.yml` runs on every push, pull request and manual dispatch. It provisions JDK 17, Android SDK 37 and Gradle 9.6.0, runs unit tests, assembles the debug APK and uploads the APK artifact for 14 days.

AGP 9+ provides built-in Kotlin. The project uses the Kotlin 2.5.0 Compose compiler plugin and does not apply the legacy Kotlin Android plugin.

The project does not yet contain the official Gradle Wrapper JAR. CI provisions Gradle directly. Generate and validate the standard wrapper from a local Gradle 9.6.0 installation before making wrapper-based builds the required path.

## Licensing
Daymark source code is licensed under GNU GPL v3.0 only. See the root `LICENSE` file. Third-party dependencies retain their own licenses.
