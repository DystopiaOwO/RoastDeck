package uk.dystopiaowo.artisanmobile.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import uk.dystopiaowo.artisanmobile.roast.RoastChannelSemanticRole

class ChannelSemanticRoleDefaultsTest {
    @Test
    fun olomoProfileDefaultsChannelOneToBeanAndChannelTwoToEnvironment() {
        assertEquals(
            RoastChannelSemanticRole.BT,
            defaultChannelSemanticRole(BuiltInDeviceProfiles.OLOMO_PROFILE_ID, "channel-1"),
        )
        assertEquals(
            RoastChannelSemanticRole.ET,
            defaultChannelSemanticRole(BuiltInDeviceProfiles.OLOMO_PROFILE_ID, "channel-2"),
        )
        assertEquals(
            RoastChannelSemanticRole.BT,
            defaultChannelSemanticRole(BuiltInDeviceProfiles.OLOMO_PROFILE_ID, " Channel1 "),
        )
        assertEquals(
            RoastChannelSemanticRole.ET,
            defaultChannelSemanticRole(BuiltInDeviceProfiles.OLOMO_PROFILE_ID, "CHANNEL2"),
        )
    }

    @Test
    fun otherProfilesDoNotInferFromChannelPosition() {
        assertEquals(
            RoastChannelSemanticRole.OTHER,
            defaultChannelSemanticRole("custom-profile", "channel-1"),
        )
        assertEquals(
            RoastChannelSemanticRole.OTHER,
            defaultChannelSemanticRole("custom-profile", "channel-2"),
        )
    }

    @Test
    fun emptyStoreUsesOlomoDefaultWithoutWritingPreferences() {
        val preferences = MemoryChannelSemanticPreferences()
        val store = ChannelSemanticStore(preferences)

        assertEquals(RoastChannelSemanticRole.BT, store.role(BuiltInDeviceProfiles.OLOMO, "channel-1"))
        assertEquals(RoastChannelSemanticRole.ET, store.role(BuiltInDeviceProfiles.OLOMO, "channel-2"))
        assertEquals(emptyMap<String, String>(), preferences.values)
    }

    @Test
    fun savedMappingSurvivesTheNewDefault() {
        val preferences = MemoryChannelSemanticPreferences()
        preferences.values["olomo::channel-1"] = RoastChannelSemanticRole.ET.name
        preferences.values["olomo::channel-2"] = RoastChannelSemanticRole.BT.name
        val before = preferences.values.toMap()
        val store = ChannelSemanticStore(preferences)

        assertEquals(RoastChannelSemanticRole.ET, store.role(BuiltInDeviceProfiles.OLOMO, "channel-1"))
        assertEquals(RoastChannelSemanticRole.BT, store.role(BuiltInDeviceProfiles.OLOMO, "channel-2"))
        assertEquals(before, preferences.values)
    }

    @Test
    fun assigningTheOtherTemperatureRoleSwapsAndPersistsBothChannels() {
        val preferences = MemoryChannelSemanticPreferences()
        val store = ChannelSemanticStore(preferences)

        store.setRole(BuiltInDeviceProfiles.OLOMO, "channel-1", RoastChannelSemanticRole.ET)

        assertEquals(RoastChannelSemanticRole.ET, store.role(BuiltInDeviceProfiles.OLOMO, "channel-1"))
        assertEquals(RoastChannelSemanticRole.BT, store.role(BuiltInDeviceProfiles.OLOMO, "channel-2"))
        assertEquals(
            mapOf(
                "olomo::channel-1" to RoastChannelSemanticRole.ET.name,
                "olomo::channel-2" to RoastChannelSemanticRole.BT.name,
            ),
            preferences.values,
        )

        val reloaded = ChannelSemanticStore(preferences)
        assertEquals(RoastChannelSemanticRole.ET, reloaded.role(BuiltInDeviceProfiles.OLOMO, "channel-1"))
        assertEquals(RoastChannelSemanticRole.BT, reloaded.role(BuiltInDeviceProfiles.OLOMO, "channel-2"))
    }

    @Test
    fun swappingAgainRestoresBeanOnChannelOneWithoutDroppingPersistence() {
        val preferences = MemoryChannelSemanticPreferences()
        val store = ChannelSemanticStore(preferences)
        store.setRole(BuiltInDeviceProfiles.OLOMO, "channel-1", RoastChannelSemanticRole.ET)
        store.setRole(BuiltInDeviceProfiles.OLOMO, "channel-1", RoastChannelSemanticRole.BT)

        assertEquals(RoastChannelSemanticRole.BT, store.role(BuiltInDeviceProfiles.OLOMO, "channel-1"))
        assertEquals(RoastChannelSemanticRole.ET, store.role(BuiltInDeviceProfiles.OLOMO, "channel-2"))
        assertFalse(preferences.values.isEmpty())
    }

    @Test
    fun oneStoredTemperatureKeyKeepsTheComplementaryPartner() {
        assertSingleStoredPair("channel-1", RoastChannelSemanticRole.BT, RoastChannelSemanticRole.BT, RoastChannelSemanticRole.ET)
        assertSingleStoredPair("channel-1", RoastChannelSemanticRole.ET, RoastChannelSemanticRole.ET, RoastChannelSemanticRole.BT)
        assertSingleStoredPair("channel-2", RoastChannelSemanticRole.BT, RoastChannelSemanticRole.ET, RoastChannelSemanticRole.BT)
        assertSingleStoredPair("channel-2", RoastChannelSemanticRole.ET, RoastChannelSemanticRole.BT, RoastChannelSemanticRole.ET)
    }

    @Test
    fun setRoleKeepsTheOtherOlomoChannelComplementary() {
        val preferences = MemoryChannelSemanticPreferences()
        preferences.values["olomo::channel-1"] = RoastChannelSemanticRole.ET.name
        val store = ChannelSemanticStore(preferences)

        store.setRole(BuiltInDeviceProfiles.OLOMO, "channel-1", RoastChannelSemanticRole.ET)

        assertEquals(RoastChannelSemanticRole.ET, store.role(BuiltInDeviceProfiles.OLOMO, "channel-1"))
        assertEquals(RoastChannelSemanticRole.BT, store.role(BuiltInDeviceProfiles.OLOMO, "channel-2"))
        assertEquals(
            mapOf(
                "olomo::channel-1" to RoastChannelSemanticRole.ET.name,
                "olomo::channel-2" to RoastChannelSemanticRole.BT.name,
            ),
            preferences.values,
        )
    }

    @Test
    fun twoChannelsStoredAsTheSameTemperatureRoleAreReadAsAComplementaryPair() {
        val preferences = MemoryChannelSemanticPreferences()
        preferences.values["olomo::channel-1"] = RoastChannelSemanticRole.BT.name
        preferences.values["olomo::channel-2"] = RoastChannelSemanticRole.BT.name
        val store = ChannelSemanticStore(preferences)

        assertEquals(RoastChannelSemanticRole.BT, store.role(BuiltInDeviceProfiles.OLOMO, "channel-1"))
        assertEquals(RoastChannelSemanticRole.ET, store.role(BuiltInDeviceProfiles.OLOMO, "channel-2"))

        store.setRole(BuiltInDeviceProfiles.OLOMO, "channel-2", RoastChannelSemanticRole.BT)
        assertEquals(RoastChannelSemanticRole.ET.name, preferences.values["olomo::channel-1"])
        assertEquals(RoastChannelSemanticRole.BT.name, preferences.values["olomo::channel-2"])
    }

    @Test
    fun unrecognizedSavedValueStaysStoredAndDoesNotBecomeTheNewDefault() {
        val preferences = MemoryChannelSemanticPreferences()
        preferences.values["olomo::channel-1"] = "NOT_A_ROLE"
        val store = ChannelSemanticStore(preferences)

        assertEquals(RoastChannelSemanticRole.OTHER, store.role(BuiltInDeviceProfiles.OLOMO, "channel-1"))
        assertEquals("NOT_A_ROLE", preferences.values["olomo::channel-1"])
    }

    @Test
    fun snapshotWithBothChannelsOtherDoesNotApplyTheOlomoDefault() {
        val preferences = MemoryChannelSemanticPreferences()
        preferences.values["olomo::channel-1"] = RoastChannelSemanticRole.OTHER.name
        preferences.values["olomo::channel-2"] = RoastChannelSemanticRole.OTHER.name
        val before = preferences.values.toMap()
        val store = ChannelSemanticStore(preferences)

        assertEquals(
            mapOf(
                "channel-1" to RoastChannelSemanticRole.OTHER,
                "channel-2" to RoastChannelSemanticRole.OTHER,
            ),
            store.snapshot(BuiltInDeviceProfiles.OLOMO),
        )
        assertEquals(before, preferences.values)
    }

    @Test
    fun setRoleOtherOnTheOnlySavedTemperatureKeyKeepsTheImpliedPartner() {
        assertOtherMaterializesPartner("channel-1", RoastChannelSemanticRole.ET, RoastChannelSemanticRole.BT)
        assertOtherMaterializesPartner("channel-1", RoastChannelSemanticRole.BT, RoastChannelSemanticRole.ET)
        assertOtherMaterializesPartner("channel-2", RoastChannelSemanticRole.BT, RoastChannelSemanticRole.ET)
        assertOtherMaterializesPartner("channel-2", RoastChannelSemanticRole.ET, RoastChannelSemanticRole.BT)
    }

    @Test
    fun setRoleOtherOnAnUnsavedChannelDoesNotRewriteTheDefaultPartner() {
        val preferences = MemoryChannelSemanticPreferences()
        val store = ChannelSemanticStore(preferences)

        store.setRole(BuiltInDeviceProfiles.OLOMO, "channel-1", RoastChannelSemanticRole.OTHER)

        assertEquals(RoastChannelSemanticRole.OTHER, store.role(BuiltInDeviceProfiles.OLOMO, "channel-1"))
        assertEquals(RoastChannelSemanticRole.ET, store.role(BuiltInDeviceProfiles.OLOMO, "channel-2"))
        assertEquals(
            mapOf("olomo::channel-1" to RoastChannelSemanticRole.OTHER.name),
            preferences.values,
        )
    }

    @Test
    fun setRoleOtherLeavesAnAlreadyStoredPartnerUntouched() {
        val preferences = MemoryChannelSemanticPreferences()
        preferences.values["olomo::channel-1"] = RoastChannelSemanticRole.ET.name
        preferences.values["olomo::channel-2"] = RoastChannelSemanticRole.BT.name
        val store = ChannelSemanticStore(preferences)

        store.setRole(BuiltInDeviceProfiles.OLOMO, "channel-1", RoastChannelSemanticRole.OTHER)

        assertEquals(RoastChannelSemanticRole.OTHER, store.role(BuiltInDeviceProfiles.OLOMO, "channel-1"))
        assertEquals(RoastChannelSemanticRole.BT, store.role(BuiltInDeviceProfiles.OLOMO, "channel-2"))
        assertEquals(RoastChannelSemanticRole.BT.name, preferences.values["olomo::channel-2"])
    }

    private fun assertSingleStoredPair(
        storedChannelId: String,
        storedRole: RoastChannelSemanticRole,
        channelOne: RoastChannelSemanticRole,
        channelTwo: RoastChannelSemanticRole,
    ) {
        val preferences = MemoryChannelSemanticPreferences()
        preferences.values["olomo::$storedChannelId"] = storedRole.name
        val before = preferences.values.toMap()
        val store = ChannelSemanticStore(preferences)

        assertEquals(channelOne, store.role(BuiltInDeviceProfiles.OLOMO, "channel-1"))
        assertEquals(channelTwo, store.role(BuiltInDeviceProfiles.OLOMO, "channel-2"))
        assertEquals(before, preferences.values)
    }

    private fun assertOtherMaterializesPartner(
        storedChannelId: String,
        storedRole: RoastChannelSemanticRole,
        partnerRole: RoastChannelSemanticRole,
    ) {
        val preferences = MemoryChannelSemanticPreferences()
        preferences.values["olomo::$storedChannelId"] = storedRole.name
        val store = ChannelSemanticStore(preferences)

        store.setRole(BuiltInDeviceProfiles.OLOMO, storedChannelId, RoastChannelSemanticRole.OTHER)

        val partnerId = if (storedChannelId == "channel-1") "channel-2" else "channel-1"
        assertEquals(RoastChannelSemanticRole.OTHER, store.role(BuiltInDeviceProfiles.OLOMO, storedChannelId))
        assertEquals(partnerRole, store.role(BuiltInDeviceProfiles.OLOMO, partnerId))
        assertEquals(RoastChannelSemanticRole.OTHER.name, preferences.values["olomo::$storedChannelId"])
        assertEquals(partnerRole.name, preferences.values["olomo::$partnerId"])
    }

    private class MemoryChannelSemanticPreferences : ChannelSemanticPreferences {
        val values = linkedMapOf<String, String>()

        override fun getString(key: String): String? = values[key]

        override fun putStrings(entries: Map<String, String>) {
            values.putAll(entries)
        }

        override fun remove(key: String) {
            values.remove(key)
        }
    }
}
