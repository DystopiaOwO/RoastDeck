# RoastDeck

English | [繁體中文](README.zh-TW.md)

**RoastDeck** is an independent open-source Android coffee roasting monitor (Apache License 2.0) supporting **OLOMO Bluetooth coffee roasters** (Bluetooth Classic SPP + Modbus RTU) with live temperature sampling, roast curves / RoR tracking, roast event markers, and **`.alog` export** compatible with [Artisan](https://github.com/artisan-roaster-scope/artisan).

Rather than tying the app to a single roaster or control board, RoastDeck is built around an extensible device architecture where different roasters connect via Device Profiles and Drivers. **OLOMO** is the first built-in supported roaster and serves as the factory default profile on first launch.

> **Disclaimer**: RoastDeck is an independent open-source project and is not affiliated with, endorsed by, or sponsored by the [Artisan](https://github.com/artisan-roaster-scope/artisan) project or its maintainers. RoastDeck only provides `.alog` file export compatible with Artisan.

## Key Features

- **OLOMO Bluetooth Roaster Connection**: Reads Bean Temperature (BT) and Environment Temperature (ET) over Android Bluetooth Classic SPP using standard Modbus RTU (FC03).
- **Live Roast Workbench**: Real-time ET / BT roast curves, Rate of Rise (RoR) calculation, roast event markers (Charge, Turning Point, Dry End, First Crack, Second Crack, Drop, Custom), and local session persistence.
- **`.alog` Export**: Export completed roast sessions to `.alog` files compatible with [Artisan](https://github.com/artisan-roaster-scope/artisan) for desktop review and analysis (see [`docs/ALOG_EXPORT.md`](docs/ALOG_EXPORT.md)).
- **Extensible Device Profiles**: Import and switch roaster profiles via local JSON without rewriting the roast session core.
- **Offline-First & Private**: Works completely offline with no `INTERNET` permission, tracking, or cloud dependencies.

> See [`docs/ROADMAP.md`](docs/ROADMAP.md) for the development roadmap and hardware verification status.

## Download & Install

### 1. Download the APK

- Download the latest APK and `.sha256` checksum from **[GitHub Releases](https://github.com/DystopiaOwO/RoastDeck/releases)**.
- Requires **Android 8.0 (API 26)** or later.
- *(Optional)* Verify the download integrity using the attached `.sha256` file:
  ```bash
  sha256sum -c roastdeck-<version>.apk.sha256
  ```

### 2. Install on Android

1. Open the downloaded `.apk` file on your Android phone or tablet.
2. When prompted, allow **Install unknown apps** for your browser or file manager.
3. Confirm the installation and launch **RoastDeck**.

### 3. Pair OLOMO & Export `.alog`

1. Power on your **OLOMO** roaster and open **Android Settings → Bluetooth**.
2. Pair with your `OLOMO` device (name prefix `OLOMO`, e.g. `OLOMO_...` or `OLOMO-...`) using PIN **`1234`**.
3. Open **RoastDeck**, grant Bluetooth permissions (Android 12+), select your paired OLOMO device on the Devices screen, and connect.
4. Start a roast session to monitor live BT/ET curves, RoR, and mark roast events.
5. After finishing a roast, open the session in **History** and tap **Export `.alog`** to save or share an Artisan-compatible `.alog` file.

## Profile Behavior

The app maintains a single `activeProfile`:

```text
First launch
→ Loads the built-in OLOMO profile by default

Import / select a new Device Profile
→ New profile immediately becomes activeProfile
→ Persisted as the new default

Next launch
→ Restores the last used profile first
→ Falls back to OLOMO if the saved profile is missing or invalid
```

The Devices screen filters paired Bluetooth devices according to the active profile's matcher (prefix `OLOMO` for the built-in OLOMO profile). Pair the device in Android Bluetooth settings first, then select it inside RoastDeck.

## Reusable Modules

The roasting domain and Android device layers are separated into two versioned Gradle modules:

- `:artisan-core` — Pure Kotlin/JVM roast session, sample, RoR, event, persistence, and `.alog` export APIs.
- `:artisan-android` — Generic Device Profile, Bluetooth SPP, Modbus RTU, Android transport adapters, plus the built-in OLOMO factory profile and channel semantic store.

The RoastDeck app (`:app`, `applicationId` / `namespace` = `uk.dystopiaowo.roastdeck`) consumes these modules and hosts the Jetpack Compose UI. To preserve compatibility with existing composite-build consumers, `:artisan-core` and `:artisan-android` currently retain their original module names and Maven coordinates (`uk.dystopiaowo.artisan:*`). See [`docs/MODULES_AND_VERSIONING.md`](docs/MODULES_AND_VERSIONING.md) for ownership, public APIs, and versioning rules.

## Architecture

```text
Android Phone / Tablet (RoastDeck)
    │
    ├─ Mobile UI (Jetpack Compose)
    ├─ Roast Session / Presentation
    ├─ Profile Registry / Active Profile Store
    ├─ Roaster Device Driver
    ├─ Protocol Client
    └─ Transport
```

First hardware path (OLOMO):

```text
Built-in OLOMO Profile
    ↓
OLOMO Device Driver
    ↓
Modbus RTU Client
    ↓
Bluetooth RFCOMM Transport
```

Standardized sample flow into the roast core:

```text
Device Driver
    ↓
Standardized Sample Stream
    ↓
Roast Session Core
    ├─ Live Chart
    ├─ RoR Engine
    ├─ Roast Events
    ├─ Persistence / History
    └─ .alog Export
```

Additional transports (BLE, USB Serial, TCP / WebSocket) or protocols can be added without modifying the Roast Session, Chart, RoR, or History core. See [`docs/DEVICE_ARCHITECTURE.md`](docs/DEVICE_ARCHITECTURE.md) for details.

## First Supported Device: OLOMO

Known OLOMO specifications:

| Item | Setting |
| --- | --- |
| Role | Built-in factory default profile |
| Device matcher | Name prefix `OLOMO` (covers `OLOMO_` and `OLOMO-`) |
| Wireless | Bluetooth, SPP after pairing |
| Pairing PIN | `1234` |
| Transport | Bluetooth Classic / SPP |
| Serial | `9600 / 8N1` |
| Timeout | `0.4 s` |
| Protocol | Modbus RTU |
| Channel 1 | Slave `1`, FC03, Register `4096 (0x1000)`, Quantity `1` |
| Channel 2 | Slave `2`, FC03, Register `4096 (0x1000)`, Quantity `1` |
| Default scale | `0.1` |
| Initial polling | `3000 ms` |

Without custom channel overrides, Channel 1 / Slave 1 maps to Bean Temperature (BT) and Channel 2 / Slave 2 maps to Environment Temperature (ET). You can swap channels on the Devices screen, and saved mappings are preserved across launches.

See [`docs/devices/OLOMO.md`](docs/devices/OLOMO.md) for full OLOMO documentation.

## Build & Test from Source

Requires **JDK 17** and **Android SDK** (`compileSdk 36`, `minSdk 26`):

```bash
./gradlew :artisan-core:test :artisan-android:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug :app:lintDebug :artisan-android:lintDebug
```

### Automated Releases

Pushing a version tag matching `v*` (e.g. `v0.1.0`) or running the **Release APK** workflow manually builds and publishes an APK with a `.sha256` checksum to [GitHub Releases](https://github.com/DystopiaOwO/RoastDeck/releases):

- When repository secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` are configured, the workflow builds a signed release APK (`roastdeck-<tag>.apk`).
- When those secrets are not configured, it falls back to a debug-signed preview APK (`roastdeck-<tag>-debug.apk`).

## Tech Stack

- Kotlin / Native Android (`minSdk 26`)
- Jetpack Compose (Material 3)
- Layered Transport / Protocol / Device Driver / Roast Session / UI architecture
- Local-first and offline-capable
- No unnecessary `INTERNET` permission, analytics, or cloud lock-in

## Documentation

- [`docs/ROADMAP.md`](docs/ROADMAP.md) — Roadmap and milestones
- [`docs/APP_ARCHITECTURE.md`](docs/APP_ARCHITECTURE.md) — App architecture design
- [`docs/DEVICE_ARCHITECTURE.md`](docs/DEVICE_ARCHITECTURE.md) — Device layering, profile activation, and extensibility
- [`docs/ALOG_EXPORT.md`](docs/ALOG_EXPORT.md) — Artisan `.alog` export format compatibility
- [`docs/ROAST_SESSION.md`](docs/ROAST_SESSION.md) — Roast Session core and standardized sample contract
- [`docs/ROAST_CHART.md`](docs/ROAST_CHART.md) — Live roast chart and semantic mapping
- [`docs/ROAST_ROR.md`](docs/ROAST_ROR.md) — RoR calculation and smoothing contract
- [`docs/ROAST_EVENTS.md`](docs/ROAST_EVENTS.md) — Roast Event model and rules
- [`docs/ROAST_PERSISTENCE.md`](docs/ROAST_PERSISTENCE.md) — Local session persistence and schema migration
- [`docs/devices/OLOMO.md`](docs/devices/OLOMO.md) — OLOMO Device Profile specification
- [`docs/MODULES_AND_VERSIONING.md`](docs/MODULES_AND_VERSIONING.md) — Reusable modules, public API, and versioning rules
- [`docs/DEVELOPMENT.md`](docs/DEVELOPMENT.md) — Development workflow and PR conventions

## License

This project is licensed under the **Apache License 2.0**. See [`LICENSE`](LICENSE) for details.

UI fonts (**Poppins** and **Noto Sans TC**) are loaded via Android Google Fonts Downloadable Fonts and licensed under the **SIL Open Font License 1.1**. See [`NOTICE`](NOTICE) for full copyright and third-party notices.
