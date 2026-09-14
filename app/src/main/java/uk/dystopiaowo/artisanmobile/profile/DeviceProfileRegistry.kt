package uk.dystopiaowo.artisanmobile.profile

class DeviceProfileRegistry(
    additionalProfiles: Iterable<DeviceProfile> = emptyList(),
) {
    private val profilesById = linkedMapOf(BuiltInDeviceProfiles.OLOMO_PROFILE_ID to BuiltInDeviceProfiles.OLOMO)

    init {
        additionalProfiles.forEach(::register)
    }

    fun register(profile: DeviceProfile) {
        require(profile.id.isNotBlank()) { "Device profile id must not be blank" }
        require(profile.id != BuiltInDeviceProfiles.OLOMO_PROFILE_ID || profile == BuiltInDeviceProfiles.OLOMO) {
            "The built-in OLOMO profile cannot be replaced"
        }
        require(profile.id !in profilesById) {
            "Device profile id already exists: ${profile.id}"
        }
        profilesById[profile.id] = profile
    }

    fun find(profileId: String?): DeviceProfile? = profileId?.let(profilesById::get)

    fun all(): List<DeviceProfile> = profilesById.values.toList()

    fun factoryDefault(): DeviceProfile = profilesById.getValue(BuiltInDeviceProfiles.OLOMO_PROFILE_ID)
}
