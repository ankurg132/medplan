# MedPlan

MedPlan is a local Android reminder for medicines you already take. It keeps the schedule on the phone, rings at the dose time, and lets you mark a dose taken, snooze it, or skip a day. It is a personal reminder and does not give medical advice.

## What it does

- Today’s doses, grouped by morning, afternoon, evening, and night
- Add a medicine with time presets, optional strength, selected days, and pill supply
- A week row that opens into this month and next month, with a skip for a future day
- A reminder that stays up for the dose window you choose in Settings (15, 30, or 60 minutes)
- Alarms that are restored after reboot, a clock change, or an app update

Reminders use `AlarmManager` for the exact time, a short foreground service for the dose window, and WorkManager to fill in upcoming doses and mark missed ones. Medicines and doses are stored in SQLite behind a `ContentProvider`.

## Requirements

- Android 8.0 (API 26) or newer
- JDK 17
- Android SDK platform 37.1 and build-tools 37.0.0

Android Studio supplies both the JDK and the SDK. On a machine where `java` is not on `PATH`, point `JAVA_HOME` at Android Studio’s JBR and `ANDROID_HOME` at the SDK before running Gradle.

## Build a debug APK

```bash
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`.

## Release

Push a version tag to build a signed release APK and publish it on the GitHub Release for that tag:

```bash
git tag v1.0.0
git push origin v1.0.0
```

The [Release APK](.github/workflows/release.yml) workflow can also be started by hand from the Actions tab. A manual run uploads the APK as a workflow artifact. A tag run uploads the artifact and attaches `MedPlan-<version>.apk` to the GitHub Release. The tag name, without the leading `v`, becomes `versionName`. `versionCode` is the GitHub Actions run number.

### Signing key

Add these repository secrets so every release is signed with the same key. Android can then install a newer APK over the previous one.

| Secret | Value |
| --- | --- |
| `KEYSTORE_BASE64` | Base64 of the `.jks` file |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias |
| `KEY_PASSWORD` | Key password |

Create the key once and keep the file outside the repo:

```bash
keytool -genkeypair -v \
  -keystore medplan-release.jks \
  -alias medplan \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000

base64 -i medplan-release.jks | pbcopy
```

`base64 -i` is the macOS form. On Linux, use `base64 -w 0 medplan-release.jks`.

Until those secrets exist, the workflow still signs the APK, but it creates a new key for that run. A later release will not update an install made with a different key.

To build a signed release on your own machine, set the same values as environment variables and run the release task:

```bash
export MEDPLAN_KEYSTORE="$PWD/medplan-release.jks"
export MEDPLAN_KEYSTORE_PASSWORD="your-store-password"
export MEDPLAN_KEY_ALIAS="medplan"
export MEDPLAN_KEY_PASSWORD="your-key-password"
export MEDPLAN_VERSION_NAME="1.0.0"
export MEDPLAN_VERSION_CODE="1"
./gradlew :app:assembleRelease
```

The signed APK is written to `app/build/outputs/apk/release/`.

## On the phone

Allow notifications and exact alarms when MedPlan asks. Exact alarms are what make a dose fire at the chosen minute. After install, open the app once so the next doses can be scheduled.
