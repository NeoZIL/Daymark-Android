# Continuous Integration

The workflow is defined in [`.github/workflows/android-ci.yml`](../.github/workflows/android-ci.yml).

## Toolchain

- JDK 17
- Node 24-compatible GitHub Actions: `android-actions/setup-android@v4.0.4`, `actions/upload-artifact@v7.0.2`
- Android SDK platform `android-37.2`
- Android Build Tools `36.0.0`
- Gradle `9.9.4` provisioned directly by GitHub Actions
- Compile SDK 37; target SDK 36; minimum SDK 26

The repository currently has no Gradle Wrapper JAR, so CI invokes the provisioned `gradle` command directly. The workflow uses the latest supported Gradle 9.9.4 with AGP 9.1.1 (minimum Gradle 9.3.1).

## Fast validation on every push and pull request

The required development path runs:

1. `:app:testDebugUnitTest`
2. `:app:assembleDebug`
3. `:app:compileDebugAndroidTestKotlin`
4. Debug APK size reporting and a 14-day debug artifact upload.

This path deliberately does not assemble the release variant, sign an APK, or boot an emulator. It catches unit-test, debug compilation and Android test-source compilation failures without making every development push behave like a release.

The Room/KSP variant work remains in separate Gradle invocations. Do not combine debug and release KSP processing into one parallel Gradle task graph because both variants export to the same schema directory.

## Optional integration and release checkpoints

Use **Actions → Android CI → Run workflow** on the desired branch for the optional emulator suite and for an explicitly requested release build. The two inputs are independent:

- **Build release**: assembles the release APK, signs it with the configured GitHub Actions secrets/variables, verifies the APK signature and zip alignment, and uploads `daymark-release-signed-<commit>`.
- **Run instrumentation**: boots the API 35 Google APIs emulator and runs `:app:connectedDebugAndroidTest`.

The dedicated 0.4.3 work branch also has a guarded release trigger: a push whose commit message contains `[build-release]` starts release assembly/signing after fast validation passes. Emulator runtime tests remain manual-dispatch-only and are not run by an ordinary push or pull request.

## Signing and artifacts

- Ordinary push and pull-request runs upload only the debug APK.
- Release signing runs when the manual **Build release** input is selected, or on the guarded 0.4.3 work-branch push trigger containing `[build-release]`.
- The emulator job runs only when the manual **Run instrumentation** input is selected.
- Keep the keystore, passwords and private signing material out of the repository.

A passing fast-validation run proves unit tests and the listed compilation tasks passed. It does not prove emulator runtime behaviour, physical-device installation, data migration parity or Play Store acceptance. A successful signing job verifies the uploaded artifact signature, not device compatibility.

## Downloading a build

Open the repository's **Actions** tab, select the successful **Android CI** run for the commit, and download its `daymark-debug-<commit>` artifact. For a signed release, select a run where the manual **Build release** input was enabled or the guarded 0.4.3 push trigger ran, then download `daymark-release-signed-<commit>`.
