package uk.dystopiaowo.artisanmobile.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BuiltInDeviceProfilesTest {
    @Test
    fun bondedOlomoNamesWithHyphensOrUnderscoresAreVisible() {
        val recordedDeviceName = syntheticReplayLines()
            .first { it.startsWith("# device_name=") }.substringAfter('=')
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
    fun syntheticReplayFixturePreservesTheReportedScenario() {
        val lines = syntheticReplayLines()
        assertTrue(lines.first().contains("SYNTHETIC REPLAY"))
        assertTrue(lines.contains("# channel_1=BT"))
        assertTrue(lines.contains("# channel_2=ET"))

        val rows = lines.filterNot { it.startsWith("#") }.drop(1).map { it.split(',') }
        val samples = rows.filter { it[0] == "sample" }
        val times = samples.map { it[1].toInt() }
        assertEquals(183, times.last { it <= 183 })
        assertEquals(311, times.first { it > 183 })
        assertTrue(times.zipWithNext().all { (before, after) ->
            (before == 183 && after == 311) || after - before in 1..3
        })

        val events = rows.filter { it[0] == "event" }
        assertEquals(setOf("charge", "dry_end", "first_crack_start", "drop"), events.map { it[4] }.toSet())
        assertEquals("536", events.single { it[4] == "drop" }[1])
        val beforeDrop = samples.single { it[1] == "533" }[2].toDouble()
        val atDrop = samples.single { it[1] == "536" }[2].toDouble()
        assertTrue(atDrop < beforeDrop - 10.0)
    }

    private fun syntheticReplayLines(): List<String> = checkNotNull(
        javaClass.getResourceAsStream("/fixtures/olomo-2026-11-06-synthetic-replay.csv"),
    ).bufferedReader(Charsets.UTF_8).use { it.readLines() }
}
