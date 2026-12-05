# Icon Studio

A colorful Android icon customizer starter project.

## Current MVP
- Lists launchable apps installed on the device.
- Lets you choose a color palette.
- Requests Android's pinned-shortcut confirmation for an individual app, using a generated colorful letter icon.
- Targets Android 8.0+ (API 26+) and is suitable for testing on a Pixel.

## Important Android limitation
Android does not let an ordinary app silently replace another app's launcher icon. The individual option creates a separate home-screen shortcut after the user approves the system prompt; it does not overwrite the original app icon. Bulk icon-pack application requires a compatible third-party launcher and a launcher-specific icon-pack integration (for example CandyBar/Blueprint). This first commit does not claim that bulk Apply is implemented.

## Build
Open this repository in Android Studio (JDK 17, Android SDK 35), then build the app debug variant. GitHub Actions builds the debug APK and uploads it as an artifact.

## Privacy
The app enumerates launcher activities locally to display installed apps. It does not upload the app list or collect analytics.
