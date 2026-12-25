# Getting Started

## Requirements
- Android Studio with Kotlin and Compose support.
- JDK 17.
- Android SDK Platform 36.
- Android Build Tools 36.0.0.
- Gradle 8.13.

## Open the project
1. Extract the project archive or clone the repository.
2. Open the `daymark-android` folder in Android Studio.
3. Configure the Gradle JDK to JDK 17.
4. Use Gradle 8.13 when prompted.
5. Install Android SDK Platform 36 and Build Tools 36.0.0 if Android Studio requests them.
6. Sync and run the `app` configuration.

## Current prototype boundaries
The dashboard's sample habit state is stored in Compose memory. It resets after process death. Persistent Room storage, real scheduling and streak calculations, real completion history, notifications, Glance widgets, Google authentication and Drive backup are subsequent milestones.

The calendar and insights screens are visual previews. They must not be interpreted as real historical analytics until the persistence and tracking milestones are complete.

## Continuous integration
`.github/workflows/android-ci.yml` runs on every push, pull request and manual dispatch. It provisions JDK 17, Android SDK 36 and Gradle 8.13, runs unit tests, assembles the debug APK, then uploads the APK as a workflow artifact for 14 days.

The project does not yet contain the official Gradle Wrapper JAR. CI therefore provisions Gradle directly. Generate and validate the standard wrapper from a local Gradle 8.13 installation before switching to wrapper-based builds.
