# Reusable modules and versioning

## Ownership

| Module | Owns | Must not own |
| --- | --- | --- |
| `artisan-core` | Roast profile metadata, `RoastSample`, `RoastSession`, snapshots, RoR, roast events, session serialization and persistence contracts, `RoastChannelSemanticRole` | Android, Compose, chart libraries, Bluetooth, Modbus, vendor profiles, channel-default policy |
| `artisan-android` | Generic `DeviceProfile` API and registry, generic transport/protocol contracts, Bluetooth Classic SPP and Modbus RTU adapters, the public OLOMO factory profile, and OLOMO channel semantic defaults / swap store | App UI, chart labels, pairing PIN, vendor settings-file names, local paths |
| `app` | Compose screens, App lifecycle, chart labels such as 「溫度 A／溫度 B」, and wiring `ChannelSemanticStore(context)` to the shared profile | A second copy of OLOMO defaults, swap rules, or the factory profile |

The existing API packages are kept stable for this extraction: `uk.dystopiaowo.artisanmobile.roast`, `.profile`, `.transport`, `.protocol`, and `.domain`. CoffeeRoastAI imports the public roast domain API from `artisan-core` and may import the public OLOMO profile and channel store from `artisan-android`. It does not import Artisan UI.

## Public API surface

`artisan-core` exposes the domain values and contracts CoffeeRoastAI needs: `RoastSession`, `RoastSample`, `RoastChannelReading`, `RoastSessionSnapshot`, `RoastEvent`, `RoastEventStore`, `RoastSessionRepository`, `RoastJournalRepository`, and versioned session serialization types. Persistence implementations remain replaceable behind those contracts.

`artisan-android` exposes reusable `DeviceProfile` / registry contracts, Bluetooth device and SPP transport APIs, and the generic Modbus RTU client. It also exposes the public OLOMO factory profile and the channel semantic store. Consumers that only compile `artisan-core` and `artisan-android` can use those types without the Artisan `app` module.

The shared OLOMO profile contains interoperability parameters only: profile id `olomo`, display name, the standard Bluetooth SPP UUID, the `OLOMO` discovery prefix, Modbus RTU timeout, the two temperature channels (slave, register, scale, unit), and the 3000 ms poll interval. Pairing PIN, vendor settings-file names, and local paths stay out of this module. `RoastChannelSemanticRole` stays in `artisan-core`; the default and swap policy that uses `DeviceProfile` stays in `artisan-android`.

Public channel API, package `uk.dystopiaowo.artisanmobile.profile`:

```kotlin
object BuiltInDeviceProfiles {
    const val OLOMO_PROFILE_ID: String
    const val STANDARD_SPP_UUID: String
    val OLOMO: DeviceProfile
}

fun defaultChannelSemanticRole(profileId: String?, channelId: String): RoastChannelSemanticRole

class ChannelSemanticStore {
    constructor(context: Context)
    fun role(profile: DeviceProfile, channelId: String): RoastChannelSemanticRole
    fun setRole(profile: DeviceProfile, channelId: String, role: RoastChannelSemanticRole)
    fun clear(profile: DeviceProfile, channelId: String)
    fun snapshot(profile: DeviceProfile): Map<String, RoastChannelSemanticRole>
}
```

`RoastChannelSemanticRole` (`ET`, `BT`, `OTHER`) is `uk.dystopiaowo.artisanmobile.roast.RoastChannelSemanticRole` in `artisan-core`. Android persistence uses SharedPreferences file `channel-semantic-mapping` and keys `<profileId>::<channelId>`. Reading does not write. A consumer that only needs the unresolved default can call `defaultChannelSemanticRole` without a store.

```kotlin
implementation("uk.dystopiaowo.artisan:artisan-android:0.1.0")
// artisan-android exposes artisan-core as api, so RoastChannelSemanticRole is available.
// Direct core coordinate: uk.dystopiaowo.artisan:artisan-core:0.1.0

val profile = BuiltInDeviceProfiles.OLOMO
val store = ChannelSemanticStore(context)
val roles = store.snapshot(profile) // no saved keys: channel-1 = BT, channel-2 = ET
store.setRole(profile, "channel-1", RoastChannelSemanticRole.ET) // also writes channel-2 = BT
```

ART-69 adds this API on the existing unpublished `0.1.0` coordinates. This change does not publish a Maven artifact or tag. CoffeeRoastAI keeps the `0.1.0` dependency lines and advances the submodule gitlink. The patch-version rule above applies when a version is actually published.

## Version and compatibility policy

Modules publish the same `uk.dystopiaowo.artisan` group. This repository starts at `0.1.0`:

- Within `0.y`, additive, source-compatible API changes increment `z`.
- Removing/renaming a public type or member, changing its meaning or invariants, or changing persisted wire compatibility increments `y` and requires a CoffeeRoastAI migration note.
- After `1.0.0`, normal SemVer major/minor/patch rules apply.

Every public API change must be visible in the module source diff and in this API inventory. The Artisan App build/tests catch internal call-site breaks; the CoffeeRoastAI composite build and integration test are the consumer compatibility gate. A breaking change is not accepted until both repos pin and build the new version, and the CoffeeRoastAI migration is documented. Do not treat a green Artisan-only build as consumer compatibility evidence.

## Dependency and pin strategy

CoffeeRoastAI uses a Gradle composite build backed by an Artisan Mobile Git submodule at `android-app/external/artisan-mobile`. The CoffeeRoastAI Git tree records the submodule commit, so it pins an immutable source SHA without copying reusable code. Its dependency declarations name `uk.dystopiaowo.artisan:artisan-core:0.1.0` and `uk.dystopiaowo.artisan:artisan-android:0.1.0`; Gradle composite substitution resolves those coordinates from the pinned checkout. Keep the declared module version and gitlink SHA together in every upgrade.

Normal CoffeeRoastAI setup:

```powershell
git submodule update --init android-app/external/artisan-mobile
cd android-app
./gradlew.bat :app:assembleDebug :core:roast:testDebugUnitTest
```

For simultaneous Artisan module development, point the composite at another checkout without changing the committed pin:

```powershell
./gradlew.bat -PartisanMobileBuild=C:\artisan-mobile-art29 :app:assembleDebug
```

Use the pinned submodule checkout for CI and reproducible builds. Maven publication is a future release channel; until a tagged release is published, the composite build is the supported dependency route. Never replace it with copied source or a moving branch dependency.

## Upgrade procedure

1. Select a reviewed Artisan commit or release tag and update the submodule gitlink to that exact SHA.
2. Update the dependency coordinate if the module version changed; record the old and new commit/version pair in CoffeeRoastAI's integration documentation.
3. Review public API and persistence schema changes in the Artisan module diff; handle every breaking migration in CoffeeRoastAI's `core:roast` adapter.
4. Run Artisan core/Android module tests, the independent Artisan App unit tests/build/lint, and CoffeeRoastAI's `core:roast` tests and App build/lint against the selected pin.
5. Merge the Artisan module PR first, then the CoffeeRoastAI PR that pins its merged commit. Keep the two commits/PRs independently reviewable.

`artisan-android` is available for future device integration, but this dependency does not freeze OLOMO protocol behavior. ART-8 remains the hardware/protocol gate; ART-30 owns production OLOMO source integration.
