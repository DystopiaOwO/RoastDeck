package uk.dystopiaowo.artisanmobile.profile

import android.content.Context
import java.util.Locale
import uk.dystopiaowo.artisanmobile.roast.RoastChannelSemanticRole

/**
 * Lightweight profile-scoped ET/BT mapping. This is presentation/session
 * metadata, not a Modbus or transport concern.
 */
class ChannelSemanticStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun role(profile: DeviceProfile, channelId: String): RoastChannelSemanticRole {
        val explicit = preferences.getString(key(profile.id, channelId), null)
        if (explicit != null) {
            return runCatching { RoastChannelSemanticRole.valueOf(explicit) }
                .getOrDefault(RoastChannelSemanticRole.OTHER)
        }
        return defaultChannelSemanticRole(profile.id, channelId)
    }

    fun setRole(profile: DeviceProfile, channelId: String, role: RoastChannelSemanticRole) {
        require(profile.channels.any { it.id == channelId }) { "unknown profile channel: $channelId" }
        val editor = preferences.edit()
        if (role == RoastChannelSemanticRole.ET || role == RoastChannelSemanticRole.BT) {
            profile.channels.forEach { channel ->
                if (channel.id != channelId && role(profile, channel.id) == role) {
                    editor.putString(key(profile.id, channel.id), RoastChannelSemanticRole.OTHER.name)
                }
            }
        }
        editor.putString(key(profile.id, channelId), role.name).apply()
    }

    fun clear(profile: DeviceProfile, channelId: String) {
        preferences.edit().remove(key(profile.id, channelId)).apply()
    }

    fun snapshot(profile: DeviceProfile): Map<String, RoastChannelSemanticRole> =
        profile.channels.associate { channel -> channel.id to role(profile, channel.id) }

    private fun key(profileId: String, channelId: String): String = "$profileId::$channelId"

    private companion object {
        const val PREFERENCES_NAME = "channel-semantic-mapping"
    }
}

/**
 * Safe defaults from the OLOMO Artisan profile: input 1 is ET and input 2 is BT.
 * Other profiles still require explicit semantic names or user mapping.
 */
fun defaultChannelSemanticRole(profileId: String?, channelId: String): RoastChannelSemanticRole {
    val normalizedChannelId = channelId.trim().lowercase(Locale.US)
    if (profileId == BuiltInDeviceProfiles.OLOMO_PROFILE_ID) {
        when (normalizedChannelId) {
            "channel-1", "channel1" -> return RoastChannelSemanticRole.ET
            "channel-2", "channel2" -> return RoastChannelSemanticRole.BT
        }
    }
    return when (normalizedChannelId) {
        "et", "environment", "environment-temperature", "environment_temperature" -> RoastChannelSemanticRole.ET
        "bt", "bean", "bean-temperature", "bean_temperature" -> RoastChannelSemanticRole.BT
        else -> RoastChannelSemanticRole.OTHER
    }
}
