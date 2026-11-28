# JAPI

JAPI is an Android device-information application built with Kotlin and Jetpack Compose.

## Features

Based on the current source code, JAPI provides screens for:
- Device overview
- Battery information
- Hardware information
- Display information
- Network information
- Android system information
- Sensors
- Installed applications
- Search through device information
- Polish and English interface strings

## Project information

- Application ID: `com.japi.app`
- Current version: `1.0` (`versionCode` 1)
- Minimum Android version: Android 8.0 (API 26)
- Compile SDK: 35
- Target SDK: 35
- Language: Kotlin
- UI toolkit: Jetpack Compose
- Java compatibility: 17

## Build

Open this project in Android Studio and allow Gradle to sync.

The project currently contains `gradle-wrapper.properties`, but the Gradle Wrapper launch scripts and wrapper JAR are not included in the supplied archive. Until those files are added, build using an installed Gradle version compatible with the project, or regenerate the Gradle Wrapper from Android Studio/Gradle.

Typical build command after the wrapper is correctly set up:

```bash
./gradlew assembleDebug
```

## F-Droid publication checklist

Before submitting JAPI to the official F-Droid repository:

1. Choose and add an appropriate Free/Libre Open Source Software license.
2. Publish the complete source code in a public Git repository.
3. Add a public repository URL and maintainer contact details.
4. Add app icon and screenshots to the store metadata.
5. Ensure the project builds in the F-Droid build environment.
6. Prepare and validate the F-Droid metadata file.
7. Tag the release commit as `v1.0`.

**License:** MIT. See the [`LICENSE`](LICENSE) file. The copyright holder should verify that the contributor name in the notice is appropriate before publishing.
