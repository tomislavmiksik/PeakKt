# Peak

Android health dashboard that connects to Health Connect to display your fitness data with beautiful visualizations.

## Status

🚧 Work in progress

## Features

- Health Connect integration for steps, sleep, heart rate, workouts, weight, and height
- Contribution calendar for tracking daily activity
- Pull-to-refresh dashboard
- Material 3 design with custom forest green theme

## Tech Stack

- Kotlin, Jetpack Compose, Material 3
- Hilt, Room, Coroutines
- Health Connect API

## Build

```bash
./gradlew installProdRelease  # Install prod build
./gradlew installDevDebug     # Install dev build
./gradlew detekt              # Code analysis
```

## Releases

Raising the version builds a signed APK and publishes it under Releases on GitHub. Either run the
"Release" workflow in the Actions tab and pick patch, minor or major, or merge a change of
`VERSION_NAME` in `version.properties`.

To install one, open the release on the phone, download the `.apk`, and allow installs from your
browser when Android asks. Newer releases install over older ones. A copy built on a computer has
another signature: export your data and uninstall it first.

## License

MIT License - See LICENSE file

© 2025 Tomislav Miksik
