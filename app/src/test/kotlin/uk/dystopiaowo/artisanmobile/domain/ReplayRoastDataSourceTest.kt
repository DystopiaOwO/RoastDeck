package uk.dystopiaowo.artisanmobile.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplayRoastDataSourceTest {
    @Test
    fun providesOrderedReadingsWithConfiguredFields() {
        val readings = ReplayRoastDataSource().readings()

        assertEquals(61, readings.size)
        assertEquals(0, readings.first().elapsedSeconds)
        assertEquals(600, readings.last().elapsedSeconds)
        assertTrue(readings.zipWithNext().all { it.first.elapsedSeconds < it.second.elapsedSeconds })
        assertNotNull(readings.first().dutyPercent)
    }

    @Test
    fun exposesReplayEventsAtFixtureTimes() {
        val source = ReplayRoastDataSource()

        assertEquals("投豆 Charge", source.eventAt(60))
        assertEquals("一爆開始 FCs", source.eventAt(500))
        assertEquals("下豆 Drop", source.eventAt(600))
    }
}
