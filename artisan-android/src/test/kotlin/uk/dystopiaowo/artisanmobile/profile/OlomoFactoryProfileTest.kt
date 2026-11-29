package uk.dystopiaowo.artisanmobile.profile

import org.junit.Assert.assertEquals
import org.junit.Test

class OlomoFactoryProfileTest {
    @Test
    fun publicCommsParametersMatchTheInteropProfile() {
        val profile = BuiltInDeviceProfiles.OLOMO

        assertEquals(BuiltInDeviceProfiles.OLOMO_PROFILE_ID, profile.id)
        assertEquals("olomo", profile.id)
        assertEquals("OLOMO Artisan", profile.displayName)
        assertEquals(TransportKind.BLUETOOTH_CLASSIC_SPP, profile.transport.kind)
        assertEquals(BuiltInDeviceProfiles.STANDARD_SPP_UUID, profile.transport.serviceUuid)
        assertEquals("00001101-0000-1000-8000-00805F9B34FB", profile.transport.serviceUuid)
        assertEquals("OLOMO", profile.discovery.namePrefix)
        assertEquals(ProtocolKind.MODBUS_RTU, profile.protocol.kind)
        assertEquals(400L, profile.protocol.responseTimeoutMs)
        assertEquals(3000L, profile.pollingIntervalMs)
        assertEquals(listOf("channel-1", "channel-2"), profile.channels.map { it.id })

        val channelOne = profile.channels[0]
        val channelTwo = profile.channels[1]
        assertEquals(1, channelOne.slaveId)
        assertEquals(2, channelTwo.slaveId)
        assertEquals(0x1000, channelOne.registerAddress)
        assertEquals(0x1000, channelTwo.registerAddress)
        assertEquals(1, channelOne.quantity)
        assertEquals(1, channelTwo.quantity)
        assertEquals(0.1, channelOne.scale, 0.0)
        assertEquals(0.1, channelTwo.scale, 0.0)
        assertEquals("°C", channelOne.unit)
        assertEquals("°C", channelTwo.unit)
    }
}
