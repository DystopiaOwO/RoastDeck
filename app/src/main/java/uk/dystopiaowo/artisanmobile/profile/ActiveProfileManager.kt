package uk.dystopiaowo.artisanmobile.profile

interface ActiveProfileIdStore {
    fun read(): String?

    fun write(profileId: String)
}

class ActiveProfileManager(
    private val registry: DeviceProfileRegistry,
    private val store: ActiveProfileIdStore,
) {
    fun activeProfile(): DeviceProfile {
        val persistedProfile = registry.find(store.read())
        if (persistedProfile != null) {
            return persistedProfile
        }

        val fallback = registry.factoryDefault()
        store.write(fallback.id)
        return fallback
    }

    fun selectProfile(profileId: String): DeviceProfile {
        val profile = registry.find(profileId) ?: throw UnknownDeviceProfileException(profileId)
        store.write(profile.id)
        return profile
    }

    fun registerAndActivate(profile: DeviceProfile): DeviceProfile {
        registry.register(profile)
        return selectProfile(profile.id)
    }
}

class UnknownDeviceProfileException(profileId: String) :
    IllegalArgumentException("Unknown device profile: $profileId")
