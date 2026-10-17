package uk.dystopiaowo.artisanmobile.profile

import org.junit.Assert.assertTrue
import org.junit.Test

class BuiltInDeviceProfilesTest {
    @Test
    fun bondedOlomoNameWithHyphenIsVisible() {
        assertTrue(BuiltInDeviceProfiles.OLOMO.discovery.matches("OLOMO-1520008"))
    }
}
