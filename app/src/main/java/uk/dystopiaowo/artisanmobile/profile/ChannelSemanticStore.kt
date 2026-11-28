package uk.dystopiaowo.artisanmobile.profile

import android.content.Context
import android.content.SharedPreferences
import java.util.Locale
import uk.dystopiaowo.artisanmobile.roast.RoastChannelSemanticRole

/**
 * Lightweight profile-scoped ET/BT mapping. This is presentation/session
 * metadata, not a Modbus or transport concern.
 *
 * Stored keys always win over [defaultChannelSemanticRole]. Reading a profile
 * does not write preferences, so a later default change cannot overwrite a
 * mapping the user already saved.
 */
class ChannelSemanticStore internal constructor(
    private val preferences: ChannelSemanticPreferences,
) {
    constructor(context: Context) : this(
        AndroidChannelSemanticPreferences(
            context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE),
        ),
    )

    fun role(profile: DeviceProfile, channelId: String): RoastChannelSemanticRole {
        val explicit = preferences.getString(key(profile.id, channelId))
        if (explicit != null) {
            return runCatching { RoastChannelSemanticRole.valueOf(explicit) }
                .getOrDefault(RoastChannelSemanticRole.OTHER)
        }
        return defaultChannelSemanticRole(profile.id, channelId)
    }

    /**
     * Saves [role] for [channelId]. Assigning ET or BT onto the channel that
     * currently holds the other temperature role exchanges the two roles and
     * persists both, so the device-screen control remains a real swap.
     */
    fun setRole(profile: DeviceProfile, channelId: String, role: RoastChannelSemanticRole) {
        require(profile.channels.any { it.id == channelId }) { "unknown profile channel: $channelId" }
        val updates = linkedMapOf(key(profile.id, channelId) to role.name)
        if (role == RoastChannelSemanticRole.ET || role == RoastChannelSemanticRole.BT) {
            val current = role(profile, channelId)
            if (current != role) {
                val holder = profile.channels.firstOrNull { channel ->
                    channel.id != channelId && role(profile, channel.id) == role
                }
                if (holder != null) {
                    updates[key(profile.id, holder.id)] = current.name
                }
            }
        }
        preferences.putStrings(updates)
    }

    fun clear(profile: DeviceProfile, channelId: String) {
        preferences.remove(key(profile.id, channelId))
    }

    fun snapshot(profile: DeviceProfile): Map<String, RoastChannelSemanticRole> =
        profile.channels.associate { channel -> channel.id to role(profile, channel.id) }

    private fun key(profileId: String, channelId: String): String = "$profileId::$channelId"

    private companion object {
        const val PREFERENCES_NAME = "channel-semantic-mapping"
    }
}

/** Profile-scoped string store used by [ChannelSemanticStore]. */
internal interface ChannelSemanticPreferences {
    fun getString(key: String): String?
    fun putStrings(entries: Map<String, String>)
    fun remove(key: String)
}

private class AndroidChannelSemanticPreferences(
    private val preferences: SharedPreferences,
) : ChannelSemanticPreferences {
    override fun getString(key: String): String? = preferences.getString(key, null)

    override fun putStrings(entries: Map<String, String>) {
        val editor = preferences.edit()
        entries.forEach { (key, value) -> editor.putString(key, value) }
        editor.apply()
    }

    override fun remove(key: String) {
        preferences.edit().remove(key).apply()
    }
}

/**
 * OLOMO defaults follow the 2026-11-19 hardware conclusion: channel 1 is BT
 * (bean) and channel 2 is ET (environment). `artisan_olomo_211012.aset`
 * recorded the opposite input numbers; saved user mappings still override this.
 * Other profiles require an explicit semantic name or a saved mapping.
 */
fun defaultChannelSemanticRole(profileId: String?, channelId: String): RoastChannelSemanticRole {
    val normalizedChannelId = channelId.trim().lowercase(Locale.US)
    if (profileId == BuiltInDeviceProfiles.OLOMO_PROFILE_ID) {
        when (normalizedChannelId) {
            "channel-1", "channel1" -> return RoastChannelSemanticRole.BT
            "channel-2", "channel2" -> return RoastChannelSemanticRole.ET
        }
    }
    return when (normalizedChannelId) {
        "et", "environment", "environment-temperature", "environment_temperature" -> RoastChannelSemanticRole.ET
        "bt", "bean", "bean-temperature", "bean_temperature" -> RoastChannelSemanticRole.BT
        else -> RoastChannelSemanticRole.OTHER
    }
}
