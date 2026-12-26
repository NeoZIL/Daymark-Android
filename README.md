# Daymark 🌱

**A thoughtful, offline-first Android habit tracker.**

Daymark is an Android-first habit and personal-progress tracker built with Kotlin, Jetpack Compose and Material 3. Its design direction draws on multiple independent products—including Habitual, Loop, Asusual, Kadam, Streak and Compose-native trackers—without treating any one app as the base or copying their visual identity.

> **Current status: 0.4.0 — flexible tracking and expressive refinement in development.** Daymark has local SQLite persistence, dated progress logs, check-in/count/amount habit models, quick-add and custom amount logging, undo-last-entry, a live monthly calendar and history-derived starter insights. Habit editing, archive/restore and permanent deletion are the immediate next implementation milestone. Full schedules, duration and avoid habits, notes, reminders, widgets, backup/restore and complete Material 3 Expressive theming are not yet complete. The app is not a production-ready release.

The 0.4 development branch adds reusable timed sessions, optional and scheduled goals, per-habit widget/progress styles, manual calorie and body-weight tracking, refined sleep accounting, richer History/Insights and expressive interactions. CI validation is in progress; this branch is not yet a verified release.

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

- Kotlin 2.3.0
- Android Gradle Plugin 8.13.0
- Gradle 8.13 (provisioned in CI)
- Compose BOM 2026.06.01
- Material 3 1.4.0
- Minimum Android API 26; compile/target API 36
- JDK 17

The project is using a compatible API 36 toolchain. Upgrades are made only when the SDK packages and dependencies can be verified by CI.

## Build locally

1. Install Android Studio with JDK 17 and Android SDK Platform 36 / Build Tools 36.0.0.
2. Open the repository root in Android Studio.
3. Use Gradle 8.13 when prompted.
4. Sync the project and run the **app** configuration on an emulator or connected device.

The repository currently does not contain the official Gradle Wrapper JAR. CI provisions Gradle 8.13 directly. A standard wrapper should be added and validated before wrapper-based builds become the required path.

## Automatic builds

GitHub Actions runs on push, pull request and manual dispatch. It provisions JDK 17, Android SDK 36 and Gradle 8.13, runs unit tests, assembles **both debug and release APKs**, reports their sizes and uploads them as separate 14-day workflow artifacts.

The release artifact is currently **unsigned**. A private signing key and protected GitHub Actions secrets are required before producing a signed distribution build. Do not commit signing keys or passwords.

## Project documents

- [Product blueprint](docs/PRODUCT_BLUEPRINT.md)
- [Product roadmap](ROADMAP.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Design system](docs/DESIGN_SYSTEM.md)
- [Widget principles](docs/WIDGETS.md)
- [Getting started](docs/GETTING_STARTED.md)
- [Contributing](CONTRIBUTING.md)
- [Changelog](CHANGELOG.md)

## Licence

Daymark is licensed under **GNU General Public License v3.0 only**. See [LICENSE](LICENSE). Third-party dependencies retain their own licences.
