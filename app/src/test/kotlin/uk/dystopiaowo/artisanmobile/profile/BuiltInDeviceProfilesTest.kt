package uk.dystopiaowo.artisanmobile.profile

import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import uk.dystopiaowo.artisanmobile.domain.BluetoothDeviceInfo
import uk.dystopiaowo.artisanmobile.transport.BluetoothDeviceFilter

class BuiltInDeviceProfilesTest {
    @Test
    fun bondedOlomoNamesWithHyphensOrUnderscoresAreVisible() {
        val alog = alogFixtureText()
        val recordedDeviceName = pythonStringField(alog, "device_name")
        assertEquals("73949ba1-ae50-4c31-9a8f-8cbf5cb66046", pythonStringField(alog, "roastUUID"))
        assertEquals("OLOMO-1519016", recordedDeviceName)

        listOf(recordedDeviceName, "OLOMO-1520008", "OLOMO_1500000").forEach { name ->
            assertTrue("Expected $name to match", BuiltInDeviceProfiles.OLOMO.discovery.matches(name))
        }
    }

    @Test
    fun unrelatedBondedDevicesAreExcluded() {
        listOf("Bluetooth Headphones", "OTHER", "OTHER-OLOMO-1520008", "").forEach { name ->
            assertFalse("Expected $name to be excluded", BuiltInDeviceProfiles.OLOMO.discovery.matches(name))
        }
    }

    @Test
    fun syntheticBondedDeviceListUsesTheActiveProfileMatcher() {
        val devices = listOf(
            BluetoothDeviceInfo("OTHER", "01"),
            BluetoothDeviceInfo("OLOMO-1519016", "02"),
            BluetoothDeviceInfo("OLOMO_1500000", "03"),
        )
        assertEquals(
            listOf("OLOMO-1519016", "OLOMO_1500000"),
            BluetoothDeviceFilter.filter(devices, BuiltInDeviceProfiles.OLOMO.discovery).map { it.name },
        )
        assertEquals(
            listOf("OTHER"),
            BluetoothDeviceFilter.filter(devices, DiscoveryProfile("OTHER")).map { it.name },
        )
    }

    @Test
    fun realAlogFixturePreservesTheRoastGapEventsAndDrop() {
        val alog = alogFixtureText()
        val timeValues = pythonFloatList(alog, "timex")
        val channelOne = pythonFloatList(alog, "temp1")
        val channelTwo = pythonFloatList(alog, "temp2")
        assertEquals(timeValues.size, channelOne.size)
        assertEquals(timeValues.size, channelTwo.size)
        assertTrue(timeValues.zipWithNext().any { (before, after) ->
            before in 182.0..183.0 && after in 310.0..311.0
        })
        assertTrue(channelOne.last() < channelOne[channelOne.lastIndex - 1] - 10.0)
        assertTrue(channelTwo.last() < channelTwo[channelTwo.lastIndex - 1] - 10.0)

        listOf("charge", "dry_end", "first_crack_start", "drop").forEach { eventType ->
            assertTrue("Expected $eventType in the real .alog", alog.contains("'type_id': '$eventType'"))
        }
        val dropElapsedMs = checkNotNull(
            Regex("'type_id': 'drop'[^}]*?'elapsed_ms': (\\d+)").find(alog),
        ).groupValues[1].toLong()
        assertTrue(dropElapsedMs in 535_000L..537_000L)
    }

    @Test
    fun realAlogFixtureMatchesTheOriginalFile() {
        val bytes = checkNotNull(
            javaClass.getResourceAsStream("/fixtures/2026-11-06-olomo-73949ba1.alog"),
        ).use { it.readBytes() }
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        assertEquals("4b13379faad34b6069f81467b5c7739424811e3dd821f29c33593bdbe0b8154d", digest)
    }

    private fun alogFixtureText(): String = checkNotNull(
        javaClass.getResourceAsStream("/fixtures/2026-11-06-olomo-73949ba1.alog"),
    ).bufferedReader(Charsets.UTF_8).use { it.readText() }

    private fun pythonStringField(content: String, key: String): String = checkNotNull(
        Regex("'${Regex.escape(key)}'\\s*:\\s*'([^']*)'").find(content),
    ) { "Missing .alog string field '$key'" }.groupValues[1]

    private fun pythonFloatList(content: String, key: String): List<Double> {
        val field = checkNotNull(
            Regex("'${Regex.escape(key)}'\\s*:\\s*\\[([^]]*)]").find(content),
        ) { "Missing .alog list field '$key'" }.groupValues[1]
        return field.split(',').map(String::trim).filter(String::isNotEmpty).map(String::toDouble)
    }
}
