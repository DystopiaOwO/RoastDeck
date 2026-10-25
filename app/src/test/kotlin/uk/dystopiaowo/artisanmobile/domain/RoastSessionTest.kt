package uk.dystopiaowo.artisanmobile.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoastSessionTest {
    @Test
    fun requiresBeanNameBeforeMonitoring() {
        assertNull(RoastSession().startMonitoring())
        assertEquals(RoastStage.MONITORING, RoastSession(beanName = "Guji").startMonitoring()?.stage)
    }

    @Test
    fun followsTheDefinedRoastEventOrder() {
        val session = RoastSession(beanName = "Guji")
            .startMonitoring()!!
            .startRecording()!!
            .record(RoastEventType.CHARGE)!!
            .record(RoastEventType.DRY_END)!!
            .record(RoastEventType.FIRST_CRACK_START)!!
            .record(RoastEventType.DROP)!!

        assertEquals(RoastStage.COMPLETED, session.stage)
        assertEquals(4, session.events.size)
        assertTrue(session.events.any { it.type == RoastEventType.CHARGE })
    }

    @Test
    fun rejectsOutOfOrderEvents() {
        val recording = RoastSession(beanName = "Guji").startMonitoring()!!.startRecording()!!
        assertNull(recording.record(RoastEventType.DROP))
    }
}
