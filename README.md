# Daymark 🌱

**A thoughtful, offline-first Android habit tracker.**

Daymark is an Android-first habit and personal-progress tracker built with Kotlin, Jetpack Compose and Material 3. Its design direction draws on multiple independent products—including Habitual, Loop, Asusual, Kadam, Streak and Compose-native trackers—without treating any one app as the base or copying their visual identity.

> **Current status: 0.4.3-dev — daily-use reliability and record management in progress.** The work branch contains backup/restore and recovery code, a Room shadow importer and migration rehearsal, persisted sleep/timed sessions, exact-ID Undo for habit progress and newly inserted wellness/manual-sleep records, and a read-only cross-module Activity Centre in History. The Activity Centre reads the four live legacy stores and supports module/search/date filters. The Room Record Manager and Include/Exclude/edit/delete lifecycle exist in the shadow data layer but are not connected to live navigation because the actual-device backup and parity gate has not passed. This is not yet a production-ready or daily-use-certified release.

The live source of truth remains the four existing SQLiteOpenHelper stores plus SharedPreferences. No database cutover or legacy-data deletion is permitted until an external verified backup, a disposable restore/import rehearsal and exact record parity have been demonstrated on the installed device. Emulator UI execution and physical-device verification are also outstanding.

## Product direction

- **A real habit engine:** each habit has a tracking type, measurable goal, dated history and an appropriate logging interaction.
- **Progress without guilt:** missed days never erase earned progress; rest, skip, partial and missed are distinct outcomes.
- **Offline-first:** core tracking requires no account or internet connection.
- **Personal, not generic:** each habit can have its own icon, colour, schedule and unit.
- **Material 3 Expressive:** intentional typography, shape, surface, motion, theming and accessibility—not simply rounded cards.
- **User control:** edit, archive, restore, export and delete are first-class actions.
- **Private by default:** optional backup and cloud features never become prerequisites for tracking.

## Feature blueprint

The full screen-by-screen plan, micro-feature definitions, acceptance criteria, reference research and staged delivery gates are in [docs/PRODUCT_BLUEPRINT.md](docs/PRODUCT_BLUEPRINT.md).

## Technology

- Kotlin Compose plugin 2.2.10
- Android Gradle Plugin 9.1.1
- Gradle 9.3.1 (provisioned directly in CI; repository has no Gradle Wrapper JAR)
- Compose BOM 2026.06.01
- Material 3 1.5.0
- Room 2.8.5 (shadow database; not the live source of truth)
- Minimum Android API 26; compile API 37; target API 36
- JDK 17

CI installs Android platform 37.2 and Build Tools 36.0.0. This branch uses versionName 0.4.3-dev and versionCode 6.

## Build locally

1. Install Android Studio with JDK 17, Android SDK Platform 37.2 and Build Tools 36.0.0.
2. Open the repository root in Android Studio.
3. Use Gradle 9.3.1 when prompted.
4. Sync the project and run the **app** configuration on an emulator or connected device.

The repository does not currently contain the official Gradle Wrapper JAR. CI provisions Gradle 9.3.1 directly. Add and validate a wrapper before making wrapper-based builds the required path.

## Automatic builds

GitHub Actions runs on push, pull request and manual dispatch. It provisions JDK 17, Android SDK platform 37.2, Build Tools 36.0.0 and Gradle 9.3.1; runs JVM unit tests; assembles debug and release APKs; compiles Android UI-test sources; and uploads 14-day artifacts. Push and manual runs sign and verify the release APK with protected GitHub Actions secrets/variables before upload. Pull-request builds remain unsigned. Emulator UI execution is manual (workflow_dispatch), not part of ordinary pushes.

Do not commit signing keys or passwords. The current branch remains subject to the external-backup, migration-parity and physical-device verification gates in the 0.4.3 blueprint.

## Project documents

- [0.4.3 implementation blueprint and evidence ledger](docs/IMPLEMENTATION_BLUEPRINT_0.4.3.md)
- [Product blueprint](docs/PRODUCT_BLUEPRINT.md)
- [Product roadmap](ROADMAP.md)
- [Architecture](docs/ARCHITECTURE.md)
- [CI workflow and artifact guide](docs/CI.md)
- [Design system](docs/DESIGN_SYSTEM.md)
- [Widget principles](docs/WIDGETS.md)
- [Getting started](docs/GETTING_STARTED.md)
- [Contributing](CONTRIBUTING.md)
- [Changelog](CHANGELOG.md)

## Licence

Daymark is licensed under **GNU General Public License v3.0 only**. See [LICENSE](LICENSE). Third-party dependencies retain their own licences.
