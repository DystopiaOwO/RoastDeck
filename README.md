# Artisan Mobile

ART-1 Android project skeleton for the OLOMO Artisan monitoring app.

## Scope

- Kotlin Android application with `minSdk 26`.
- Android 12+ requests `BLUETOOTH_SCAN` and `BLUETOOTH_CONNECT` at runtime.
- Lists paired Bluetooth Classic devices whose names start with `OLOMO_`.
- Keeps the Android Bluetooth repository separate from the Activity/UI layer.
- Does not request Internet, Firebase, Analytics, or location permissions.

The repository was empty when ART-1 started, so this branch is the initial local project base. The remote repository currently has no `origin/main` commit.
