package uk.dystopiaowo.artisanmobile.profile

import org.junit.Assert.assertEquals
import org.junit.Test
import uk.dystopiaowo.artisanmobile.roast.RoastChannelSemanticRole

class ChannelSemanticRoleDefaultsTest {
    @Test
    fun olomoProfileUsesVerifiedInputMapping() {
        assertEquals(
            RoastChannelSemanticRole.ET,
            defaultChannelSemanticRole(BuiltInDeviceProfiles.OLOMO_PROFILE_ID, "channel-1"),
        )
        assertEquals(
            RoastChannelSemanticRole.BT,
            defaultChannelSemanticRole(BuiltInDeviceProfiles.OLOMO_PROFILE_ID, "channel-2"),
        )
    }

    @Test
    fun otherProfilesDoNotInferFromChannelPosition() {
        assertEquals(
            RoastChannelSemanticRole.OTHER,
            defaultChannelSemanticRole("custom-profile", "channel-1"),
        )
    }
}
