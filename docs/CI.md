# Continuous Integration

The Android CI workflow runs on every push, every pull request and manual dispatch.

## Checks

1. Provision JDK 17.
2. Provision Android SDK command-line tools and platform-tools.
3. Accept SDK licences and install Platform 36 / Build Tools 36.0.0.
4. Provision Gradle 8.13 (required by Android Gradle Plugin 8.13).
5. Run `:app:testDebugUnitTest`.
6. Assemble `:app:assembleDebug`.
7. Upload `app-debug.apk` as a 14-day workflow artifact.

## Downloading a debug APK

Open the repository's **Actions** tab, select the latest successful **Android CI** run, and download the `daymark-debug-<commit>` artifact.

The debug APK is an unsigned development build. It is intended for testing, not Play Store distribution.

## Required repository permissions

The workflow only needs read access to repository contents. Artifact upload is handled by the GitHub Actions artifact service. No signing keys, API keys or cloud credentials are required for this foundation build.
