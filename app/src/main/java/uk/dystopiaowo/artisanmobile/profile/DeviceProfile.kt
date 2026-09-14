package uk.dystopiaowo.artisanmobile.profile

data class DeviceProfile(
    val id: String,
    val displayName: String,
    val transport: TransportProfile,
    val discovery: DiscoveryProfile,
)

data class TransportProfile(
    val kind: TransportKind,
    val serviceUuid: String,
)

enum class TransportKind {
    BLUETOOTH_CLASSIC_SPP,
}

data class DiscoveryProfile(
    val namePrefix: String? = null,
) {
    fun matches(deviceName: String): Boolean = namePrefix?.let(deviceName::startsWith) ?: true
}
