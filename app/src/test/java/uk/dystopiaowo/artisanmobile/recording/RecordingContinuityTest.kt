package uk.dystopiaowo.artisanmobile.recording

import java.security.MessageDigest
import java.util.Locale
import kotlin.math.roundToLong
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import uk.dystopiaowo.artisanmobile.roast.RoastChannelReading
import uk.dystopiaowo.artisanmobile.roast.RoastChannelSemanticRole
import uk.dystopiaowo.artisanmobile.roast.RoastEventStore
import uk.dystopiaowo.artisanmobile.roast.RoastEventTypes
import uk.dystopiaowo.artisanmobile.roast.RoastProfileMetadata
import uk.dystopiaowo.artisanmobile.roast.RoastSample
import uk.dystopiaowo.artisanmobile.roast.RoastSampleDebugSnapshot
import uk.dystopiaowo.artisanmobile.roast.RoastSession
import uk.dystopiaowo.artisanmobile.roast.RoastSessionChannelSnapshot
import uk.dystopiaowo.artisanmobile.roast.RoastSessionObserver
import uk.dystopiaowo.artisanmobile.roast.RoastSessionSample

class RecordingContinuityTest {
    @Test
    fun realNovember6AlogReplaysItsGapsAndRoastEvents() {
        val replay = replayFixture()

        assertEquals("00000000-0000-4000-8000-000000000001", replay.sessionId)
        assertEquals("OLOMO-TEST-DEVICE", replay.deviceName)
        assertEquals(86, replay.inputSamples.size)
        assertEquals(listOf(128.115, 145.83), replay.gapsSeconds)
        assertEquals(listOf("charge", "dry_end", "first_crack_start", "drop"), replay.events.snapshot().map { it.type.id })
        assertEquals(535_750L, replay.events.snapshot().last().elapsedMillis)
        assertEquals(162.2, replay.inputSamples.last().readings.first { it.channelId == "channel-1" }.value!!, 0.001)
        assertEquals(181.3, replay.inputSamples.last().readings.first { it.channelId == "channel-2" }.value!!, 0.001)

        val markers = replay.persisted.filter { sample -> sample.readings.all { it.value == null } }
        assertEquals(2, markers.size)
        assertTrue(markers.all { sample -> sample.readings.all { it.error!!.contains("原因未知") } })
        assertTrue(replay.logs.any { it.contains("128115 ms") && it.contains("原因未知") })
        assertTrue(replay.logs.any { it.contains("145830 ms") && it.contains("原因未知") })
        assertFalse(replay.inputSamples.any { sample -> sample.readings.any { it.error != null } })
    }

    @Test
    fun recordingContinuesWhileUiObserverIsDetachedAndPersistsKnownFixtureGaps() {
        val replay = replayFixtureWithoutRecording()
        val observed = mutableListOf<Long>()
        var ui = replay.session.observe(RoastSessionObserver { observed += it.elapsedMillis })

        replay.inputSamples.forEach { sample ->
            replay.recorder.record(
                RoastSample(sample.timestampMillis, sample.readings),
                RoastSampleDebugSnapshot(),
            )
            if (sample.elapsedMillis in setOf(95_013L, 182_674L, 388_235L)) ui.close()
            if (sample.elapsedMillis in setOf(167_039L, 310_789L, 534_065L)) {
                ui = replay.session.observe(RoastSessionObserver { observed += it.elapsedMillis })
            }
        }
        ui.close()

        assertEquals(88, replay.persisted.size) // 86 real samples plus two explicit gap markers
        val hiddenSamples = replay.inputSamples.filter { it.elapsedMillis in 95_014L..167_038L }
        assertTrue(hiddenSamples.size > 10)
        assertTrue(hiddenSamples.all { real -> replay.persisted.any { it == real } })
        assertTrue(hiddenSamples.none { it.elapsedMillis in observed })
        assertEquals(310_789L, observed.first { it in 310_000L..311_000L })
        assertFalse(observed.any { it in 182_675L..310_788L })
        assertFalse(observed.any { it in 388_236L..534_064L })
        assertTrue(replay.logs.any { it.contains("原因未知") })
        assertTrue(replay.persisted.count { sample -> sample.readings.all { it.value == null } } == 2)
    }

    private fun replayFixture(): Replay {
        val replay = replayFixtureWithoutRecording()
        replay.inputSamples.forEach { sample ->
            replay.recorder.record(RoastSample(sample.timestampMillis, sample.readings), RoastSampleDebugSnapshot())
        }
        return replay
    }

    private fun replayFixtureWithoutRecording(): Replay {
        // Real samples and events; device and session identifiers are synthetic.
        val bytes = requireNotNull(javaClass.getResourceAsStream("/fixtures/olomo-recording-redacted.alog"))
            .use { it.readBytes() }
        assertEquals(40_630, bytes.size)
        assertEquals(
            "71f0361135773f7ee30ea176a35678fb56ca999dc38f9f2525e66ca9fbf2502b",
            MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { "%02x".format(Locale.ROOT, it.toInt() and 0xff) },
        )
        val text = bytes.toString(Charsets.UTF_8)
        fun field(pattern: String): String = Regex(pattern).find(text)?.groupValues?.get(1)
            ?: error(".alog fixture is missing $pattern")
        fun numberList(name: String): List<Double> = field("'${Regex.escape(name)}': \\[([^]]*)]")
            .split(',')
            .map { it.trim().toDouble() }

        val sessionId = field("'roastUUID': '([^']+)'")
        val deviceName = field("'roastertype': '([^']+)'")
        val startTime = field("'start_time_ms': (\\d+)").toLong()
        val times = numberList("timex")
        val tempEt = numberList("temp1")
        val tempBt = numberList("temp2")
        require(times.size == tempEt.size && times.size == tempBt.size)
        val channels = listOf(
            RoastSessionChannelSnapshot("channel-1", "°C", RoastChannelSemanticRole.BT, true, 0),
            RoastSessionChannelSnapshot("channel-2", "°C", RoastChannelSemanticRole.ET, true, 1),
        )
        val session = RoastSession().apply {
            start(RoastProfileMetadata("olomo", "fixture"), startTime, sessionId, "測試")
        }
        val persisted = mutableListOf<RoastSessionSample>()
        val logs = mutableListOf<String>()
        val recorder = RecordingContinuity(session, channels, 3_000, { sample, _ -> persisted += sample }, logs::add)
        val inputSamples = times.indices.map { index ->
            val elapsedMillis = (times[index] * 1000).roundToLong()
            RoastSessionSample(
                timestampMillis = startTime + elapsedMillis,
                elapsedMillis = elapsedMillis,
                readings = listOf(
                    RoastChannelReading("channel-1", tempBt[index], "°C"),
                    RoastChannelReading("channel-2", tempEt[index], "°C"),
                ),
            )
        }
        val eventIds = mapOf(
            "charge" to RoastEventTypes.CHARGE,
            "dry_end" to RoastEventTypes.DRY_END,
            "first_crack_start" to RoastEventTypes.FIRST_CRACK_START,
            "drop" to RoastEventTypes.DROP,
        )
        val events = RoastEventStore()
        Regex("'type_id': '([^']+)', 'display_name': '([^']+)', 'timestamp_ms': (\\d+), 'elapsed_ms': (\\d+)")
            .findAll(text)
            .forEach { match ->
                val type = eventIds[match.groupValues[1]] ?: error("unexpected fixture event ${match.groupValues[1]}")
                events.addEvent(session.snapshot(), type, match.groupValues[3].toLong())
            }
        require(events.snapshot().size == eventIds.size) { ".alog fixture does not contain the four known roast events" }
        val gaps = times.zipWithNext { previous, next -> next - previous }.filter { it > 9.0 }
            .map { String.format(Locale.ROOT, "%.3f", it).toDouble() }
        return Replay(sessionId, deviceName, session, inputSamples, recorder, persisted, logs, events, gaps)
    }

    private data class Replay(
        val sessionId: String,
        val deviceName: String,
        val session: RoastSession,
        val inputSamples: List<RoastSessionSample>,
        val recorder: RecordingContinuity,
        val persisted: MutableList<RoastSessionSample>,
        val logs: MutableList<String>,
        val events: RoastEventStore,
        val gapsSeconds: List<Double>,
    )
}
