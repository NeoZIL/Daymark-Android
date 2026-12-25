# Daymark 🌱

**A thoughtful habit tracker for Android. Beautiful by design, useful every day.**

Daymark is an Android-first habit tracker built with Kotlin, Jetpack Compose and Material 3 Expressive. Its visual identity pairs botanical greens, warm paper surfaces, expressive shapes, clear typography and purposeful motion.

> **Current status: 0.1.0 foundation prototype.** The app currently demonstrates the visual system, navigation, daily dashboard, sample habit interactions, create-habit dialog, calendar/insights previews and manual light/dark appearance. Habit data is still in-memory and resets after the process is killed. Room persistence, real schedule calculations, notifications, Glance widgets and Google Drive integration are planned work, not yet shipped.

## Product principles
- **Material 3 Expressive first:** distinctive shapes, confident typography, tonal surfaces and purposeful motion.
- **Offline first:** core tracking must work without an account or internet connection.
- **Progress without guilt:** rest days and skipped entries are distinct from missed goals.
- **Useful widgets:** home-screen widgets should support real interactions, not just decoration.
- **Your data stays yours:** Google sign-in and Drive backup will be optional and separately authorised.

## Technology
- Kotlin 2.3.0
- Android Gradle Plugin 8.13.0
- Gradle 8.13
- Compose BOM 2026.06.01
- Material 3 1.4.0 stable
- Minimum Android API 26; compile/target API 36
- JDK 17

The API 36 toolchain is intentionally pinned to compatible stable AndroidX releases. We will upgrade to the API 37 toolchain when the platform package is available in the standard Android SDK repository and the project can verify it in CI.

## Build locally
1. Install Android Studio with JDK 17 and Android SDK Platform 36 / Build Tools 36.0.0.
2. Open the project root in Android Studio.
3. Use Gradle 8.13 when prompted.
4. Sync the project and run the **app** configuration on an emulator or connected device.

The repository currently does not contain the official Gradle Wrapper JAR. CI provisions Gradle 8.13 directly. Generate and validate the standard wrapper before making wrapper-based builds the required path.

## Automatic builds
GitHub Actions runs on every push, pull request and manual dispatch. It provisions JDK 17, Android SDK 36 and Gradle 8.13, runs unit tests, assembles a debug APK and uploads the APK as a 14-day workflow artifact. The workflow uses read-only repository permissions and requires no signing secrets.

## Documentation
- [Product roadmap](ROADMAP.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Design system](docs/DESIGN_SYSTEM.md)
- [Widget principles](docs/WIDGETS.md)
- [Getting started](docs/GETTING_STARTED.md)
- [Contributing](CONTRIBUTING.md)
- [Changelog](CHANGELOG.md)

## License
Daymark is licensed under **GNU General Public License v3.0 only**. See [LICENSE](LICENSE). Third-party dependencies retain their own licenses.
