# Continuous Integration

The workflow is defined in [`.github/workflows/android-ci.yml`](../.github/workflows/android-ci.yml). It runs on every push, pull request and manual dispatch.

## Toolchain

- JDK 17
- Android SDK platform `android-37.2`
- Android Build Tools `36.0.0`
- Gradle `9.3.1` provisioned directly by GitHub Actions
- Compile SDK 37; target SDK 36; minimum SDK 26

The repository currently has no Gradle Wrapper JAR, so CI invokes the provisioned `gradle` command directly.

## Checks on every push and pull request

1. Run `:app:testDebugUnitTest`.
2. Assemble `:app:assembleDebug`.
3. Assemble `:app:assembleRelease`.
4. Compile Android UI regression-test sources with `:app:compileDebugAndroidTestKotlin`.
5. Report APK sizes and upload 14-day artifacts.

The emulator-backed Compose/navigation suite runs only on explicit `workflow_dispatch`. A normal push does **not** prove runtime UI behaviour on an emulator or physical device.

## Signing and artifacts

- Push and manual runs sign the release APK with configured GitHub Actions secrets/variables, verify its APK signature and zip alignment, then upload `daymark-release-signed-<commit>`.
- Pull-request runs do not access signing secrets; they upload the unsigned release APK instead.
- Both event types upload a debug APK artifact.

Keep the keystore, passwords and private signing material out of the repository. CI signing success verifies the uploaded artifact signature, not physical-device installation or Play Store acceptance.

## Downloading a build

Open the repository's **Actions** tab, select the relevant successful **Android CI** run for the commit, and download the signed release artifact for a push/manual run or the unsigned release artifact for a pull request.
