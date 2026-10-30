# UI Screenshot Catalog

This directory stores real rendered Compose screenshots used by the component
catalog. Filenames should identify the surface and mode, for example:

```text
warm-workshop-light.png
warm-workshop-dark.png
```

Each screenshot record must include:

- app commit or version;
- emulator/device model and Android version;
- theme mode and language mode;
- screen density/size;
- capture date;
- the catalog components visible in the image.

## Captured evidence

Both captures below are real Compose runtime renders from the debug APK built
from commit `19ba25ac5dfbaf8539e3c684438e3d7a5e0035ed` and installed through
wireless ADB on 2026-09-14.

| File | Device / Android | Display | Theme / language | Visible components |
| --- | --- | --- | --- | --- |
| `warm-workshop-light.png` | Samsung SM-S9280 / Android 16 | 1440x3120, 600 dpi | Light / 繁體中文 | ArtisanSection, ArtisanStatus, ArtisanAction, ArtisanMetric, ArtisanDeviceRow, ArtisanProfileRow, ArtisanDebugValue |
| `warm-workshop-dark.png` | Samsung SM-S9280 / Android 16 | 1440x3120, 600 dpi | Dark / 繁體中文 | ArtisanSection, ArtisanStatus, ArtisanAction, ArtisanMetric, ArtisanDeviceRow, ArtisanProfileRow, ArtisanDebugValue |

## ART-19 Monitor evidence

These captures are real Compose runtime renders from the ART-19 app source at
commit `982167a` and were installed through wireless ADB on 2026-09-14.
Because no OLOMO machine was available, they intentionally show the
disconnected, empty-device, and unavailable-channel states. They validate the
Monitor UI hierarchy and theme rendering only; Bluetooth SPP and polling are
not claimed as runtime-tested here.

| File | Device / Android | Display | Theme / language | Visible components |
| --- | --- | --- | --- | --- |
| `monitor-light.png` | Samsung SM-S9280 / Android 16 | 1440x3120, 600 dpi | Light / 繁體中文 | Monitor header, ArtisanStatus, Channel 1/2 ArtisanMetric, connection actions, empty device state, 通道對應 |
| `monitor-dark.png` | Samsung SM-S9280 / Android 16 | 1440x3120, 600 dpi | Dark / 繁體中文 | Monitor header, ArtisanStatus, Channel 1/2 ArtisanMetric, connection actions, empty device state, 通道對應 |

## ART-7 Device Profile management evidence

These captures are real Compose runtime renders from the ART-7 app source at
commit `ce4414fd0140339e66d7985e24803c927b1f7ea7` and were installed through
wireless ADB on 2026-09-14.
They show the built-in OLOMO profile, local JSON import entry, persisted theme
choices, and the Chinese-first management UI.

| File | Device / Android | Display | Theme / language | Visible components |
| --- | --- | --- | --- | --- |
| `profile-light.png` | Samsung SM-S9280 / Android 16 | 1440x3120, 600 dpi | Light / 繁體中文 | ArtisanAction, ArtisanSection, ArtisanStatus, ArtisanProfileRow, local JSON import action, theme mode actions |
| `profile-dark.png` | Samsung SM-S9280 / Android 16 | 1440x3120, 600 dpi | Dark / 繁體中文 | ArtisanAction, ArtisanSection, ArtisanStatus, ArtisanProfileRow, local JSON import action, theme mode actions |

The concept board generated for visual direction selection is intentionally not
copied here as screenshot evidence; it is not a runtime render.

## Other-page polish — 2026-09-19

`pages-polish/` contains real renders of `ArtisanAppActivity` on the API 36
`artisan-art14-api36` emulator, captured with
`adb -s emulator-5554 exec-out screencap -p > <file>.png` in PowerShell 7.
The viewport is 1080x1920 at 420 dpi and font scale 1.0, except `*-large.png`
(480 dpi / 360dp, font scale 1.3). Light/Dark theme is indicated in filenames;
large screenshots use Light. UI state was checked with UI Automator dumps and
visual inspection. No temperature device was connected. See
[the report](../pages-polish.md) for the flow coverage and screenshot index.
