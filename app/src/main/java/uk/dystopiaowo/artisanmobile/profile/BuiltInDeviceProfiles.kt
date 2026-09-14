package uk.dystopiaowo.artisanmobile.profile

object BuiltInDeviceProfiles {
    const val OLOMO_PROFILE_ID = "olomo"
    const val STANDARD_SPP_UUID = "00001101-0000-1000-8000-00805F9B34FB"

    val OLOMO = DeviceProfile(
        id = OLOMO_PROFILE_ID,
        displayName = "OLOMO Artisan",
        transport = TransportProfile(
            kind = TransportKind.BLUETOOTH_CLASSIC_SPP,
            serviceUuid = STANDARD_SPP_UUID,
        ),
        discovery = DiscoveryProfile(namePrefix = "OLOMO_"),
    )
}
