package uk.dystopiaowo.artisanmobile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import java.util.ArrayDeque
import java.util.concurrent.AbstractExecutorService
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import uk.dystopiaowo.artisanmobile.roast.ChargeTemperatureDropDetector
import uk.dystopiaowo.artisanmobile.roast.RoastChannelReading
import uk.dystopiaowo.artisanmobile.roast.RoastChannelSemanticRole
import uk.dystopiaowo.artisanmobile.roast.RoastCompletionRetryState
import uk.dystopiaowo.artisanmobile.roast.RoastDeviceSnapshot
import uk.dystopiaowo.artisanmobile.roast.RoastEvent
import uk.dystopiaowo.artisanmobile.roast.RoastEventStore
import uk.dystopiaowo.artisanmobile.roast.RoastEventTemperatureSnapshot
import uk.dystopiaowo.artisanmobile.roast.RoastEventTypes
import uk.dystopiaowo.artisanmobile.roast.RoastJournalRepository
import uk.dystopiaowo.artisanmobile.roast.RoastPersistedSession
import uk.dystopiaowo.artisanmobile.roast.RoastProfileMetadata
import uk.dystopiaowo.artisanmobile.roast.RoastSample
import uk.dystopiaowo.artisanmobile.roast.RoastSampleDebugSnapshot
import uk.dystopiaowo.artisanmobile.roast.RoastSession
import uk.dystopiaowo.artisanmobile.roast.RoastSessionChannelSnapshot
import uk.dystopiaowo.artisanmobile.roast.RoastSessionSample
import uk.dystopiaowo.artisanmobile.roast.RoastSessionSaveResult
import uk.dystopiaowo.artisanmobile.roast.RoastSessionSnapshot
import uk.dystopiaowo.artisanmobile.roast.RoastSessionStatus
import uk.dystopiaowo.artisanmobile.roast.RoastTimeSource
import uk.dystopiaowo.artisanmobile.ui.roast.RoastSessionViewModel

class RoastFinishReplayTest {
    @Test
    fun realAlogReplayFeedsChargeDetectorAndPreservesRecordedCharge() {
        val replay = Replay()
        val detectedCharges = replay.playSamples()
        val fixture = replay.fixture

        assertEquals("73949ba1-ae50-4c31-9a8f-8cbf5cb66046", fixture.sessionId)
        assertEquals("OLOMO-1519016", fixture.deviceName)
        assertEquals(86, fixture.samples.size)
        assertEquals(4, fixture.events.size)
        assertTrue(detectedCharges.isEmpty())

        // The real BT trace rises through its recorded Charge time and has only one low sample at roast end.
        // It cannot confirm the detector's two-sample 5 C drop rule, so replay must preserve the recorded event.
        val charge = fixture.events.single { it.type == RoastEventTypes.CHARGE }
        assertEquals(43_697L, charge.elapsedMillis)
        assertEquals(147.2, charge.temperatureSnapshot!!.values.getValue("channel-1"), 0.001)
        assertEquals(listOf("charge", "dry_end", "first_crack_start", "drop"), fixture.events.map { it.type.id })
        replay.restoreRecordedEvents()
        assertEquals(charge, replay.events.snapshot().single { it.type == RoastEventTypes.CHARGE })

        val beforeGap = fixture.samples.single { it.elapsedMillis == 182_674L }
        val afterGap = fixture.samples.single { it.elapsedMillis == 310_789L }
        assertEquals(128_115L, afterGap.elapsedMillis - beforeGap.elapsedMillis)
        assertTrue(fixture.samples.none { it.elapsedMillis > beforeGap.elapsedMillis && it.elapsedMillis < afterGap.elapsedMillis })

        val drop = fixture.events.single { it.type == RoastEventTypes.DROP }
        val lastSample = fixture.samples.last()
        assertEquals(535_750L, drop.elapsedMillis)
        assertEquals(534_065L, lastSample.elapsedMillis)
        assertEquals(162.2, lastSample.readings.single { it.channelId == "channel-1" }.value!!, 0.001)
        assertTrue(
            lastSample.readings.single { it.channelId == "channel-1" }.value!! <
                fixture.samples[fixture.samples.lastIndex - 1].readings.single { it.channelId == "channel-1" }.value!! - 20.0,
        )
    }

    @Test
    fun failedDropWriteKeepsSessionRunningAndRetrySavesOriginal536SecondDrop() {
        val replay = Replay()
        val fixture = replay.fixture
        replay.playSamples()
        replay.restoreRecordedEvents(includeDrop = false)
        val drop = fixture.events.single { it.type == RoastEventTypes.DROP }
        replay.journal.failNextDropWrites = 1

        replay.finish(drop)
        replay.runBackground()
        replay.runMain()

        assertTrue((replay.state as RoastFinishState.Failed).message.contains("出豆事件保存失敗"))
        assertTrue((replay.state as RoastFinishState.Failed).message.contains("模擬寫入失敗"))
        assertEquals(RoastSessionStatus.RUNNING, replay.session.snapshot().status)
        assertEquals(0, replay.journal.finishCalls)
        assertTrue(replay.journal.record!!.events.none { it.type == RoastEventTypes.DROP })
        assertEquals(drop, replay.visibleEvents.single { it.type == RoastEventTypes.DROP })

        // Retry the same recorded event; no replacement timestamp or sample is fabricated.
        replay.finish(drop)
        replay.runBackground()
        assertEquals(RoastSessionStatus.RUNNING, replay.session.snapshot().status)
        replay.runMain()
        assertEquals(RoastSessionStatus.STOPPED, replay.session.snapshot().status)
        replay.runBackground()
        replay.runMain()

        val completed = (replay.state as RoastFinishState.Completed).session
        assertEquals(1, replay.journal.record!!.events.count { it.type == RoastEventTypes.DROP })
        assertEquals(drop, completed.events.single { it.type == RoastEventTypes.DROP })
        assertEquals(535_750L, completed.events.single { it.type == RoastEventTypes.DROP }.elapsedMillis)
        assertEquals(535_751L, completed.snapshot.elapsedMillis)
        assertEquals(2, replay.journal.dropWriteCalls)
        assertEquals(1, replay.journal.finishCalls)
    }

    @Test
    fun invalidDropCreationIsReportedWithoutStoppingTheRealSession() {
        val replay = Replay()
        replay.playSamples()
        replay.restoreRecordedEvents(includeDrop = false)

        replay.finishAt(replay.fixture.startTimeMillis - 1, null)

        assertTrue((replay.state as RoastFinishState.Failed).message.contains("無法記錄出豆"))
        assertEquals(RoastSessionStatus.RUNNING, replay.session.snapshot().status)
        assertTrue(replay.events.snapshot().none { it.type == RoastEventTypes.DROP })
        assertEquals(0, replay.journal.dropWriteCalls)
        assertEquals(0, replay.journal.finishCalls)
        assertFalse(replay.hasPendingBackgroundWork())
    }

    @Test
    fun thrownDropWriteIsSurfacedAndDoesNotStopSession() {
        val replay = Replay()
        replay.playSamples()
        replay.restoreRecordedEvents()
        val drop = replay.fixture.events.single { it.type == RoastEventTypes.DROP }
        replay.journal.throwNextDropWrite = true

        replay.finish(drop)
        replay.runBackground()
        replay.runMain()

        assertTrue((replay.state as RoastFinishState.Failed).message.contains("模擬例外"))
        assertEquals(RoastSessionStatus.RUNNING, replay.session.snapshot().status)
        assertEquals(0, replay.journal.finishCalls)
        assertEquals(drop, replay.visibleEvents.single { it.type == RoastEventTypes.DROP })
    }

    @Test
    fun failedCompletionRetriesStoppedSessionWithoutDuplicatingRecordedDrop() {
        val replay = Replay()
        replay.playSamples()
        replay.restoreRecordedEvents()
        val drop = replay.fixture.events.single { it.type == RoastEventTypes.DROP }
        replay.journal.failNextFinish = true

        replay.finish(drop)
        replay.runBackground()
        replay.runMain()
        replay.runBackground()
        replay.runMain()
        assertTrue((replay.state as RoastFinishState.Failed).message.contains("完成保存失敗"))
        assertEquals(RoastSessionStatus.STOPPED, replay.session.snapshot().status)
        assertTrue(replay.retryState.isPending)

        replay.finish(drop)
        replay.runBackground()
        replay.runMain()
        val completed = (replay.state as RoastFinishState.Completed).session
        assertFalse(replay.retryState.isPending)
        assertEquals(1, replay.journal.dropWriteCalls)
        assertEquals(2, replay.journal.finishCalls)
        assertEquals(drop, completed.events.single { it.type == RoastEventTypes.DROP })
    }

    // These scenarios inject synthetic failures and simulate Activity recreation with a retained
    // ViewModelStore; the samples and events themselves come from the unmodified real .alog.
    @Test
    fun syntheticActivityRecreationAfterDropWriteKeepsCompletionQueueAlive() {
        val replay = RetainedReplay()
        replay.finish()
        replay.finish() // A second tap while saving must not enqueue another Drop.
        replay.drainSamples()
        replay.io.runNext() // Drop persisted; its main-thread continuation has not run yet.

        val recreated = replay.attach()
        assertSame(replay.owner, recreated)
        assertTrue(recreated.finishState is RoastFinishState.Saving)
        assertFalse(replay.io.isShutdown)
        replay.runMain()
        replay.io.runNext()
        replay.runMain()

        replay.assertCompleted(recreated)
        assertEquals(1, replay.journal.dropWriteCalls)
        assertEquals(1, replay.journal.finishCalls)
        replay.store.clear()
    }

    @Test
    fun syntheticDropFailureSurvivesActivityRecreationAndRetriesOriginalEvent() {
        val replay = RetainedReplay()
        replay.drainSamples()
        replay.journal.failNextDropWrites = 1
        replay.finish()
        replay.io.runNext()
        replay.runMain()

        val recreated = replay.attach()
        assertSame(replay.owner, recreated)
        assertTrue((recreated.finishState as RoastFinishState.Failed).message.contains("出豆事件保存失敗"))
        assertEquals(RoastSessionStatus.RUNNING, recreated.session.snapshot().status)
        assertFalse(recreated.restoreRunningSessionIfIdle(replay.journal.loadRunning()!!))
        assertEquals(replay.drop, recreated.eventsState.single { it.type == RoastEventTypes.DROP })

        // Retry with a later requested time; the original recorded Drop remains authoritative.
        recreated.finish(replay.journal, replay.drop.timestampMillis + 1_000L, null)
        replay.io.runNext()
        replay.runMain()
        replay.io.runNext()
        replay.runMain()
        replay.assertCompleted(recreated)
        assertEquals(2, replay.journal.dropWriteCalls)
        assertEquals(1, replay.journal.finishCalls)
        replay.store.clear()
    }

    @Test
    fun syntheticFinishFailureSurvivesActivityRecreationAndRetriesStoppedSession() {
        val replay = RetainedReplay()
        replay.drainSamples()
        replay.journal.failNextFinish = true
        replay.finish()
        replay.io.runNext()
        replay.runMain()
        replay.io.runNext()
        replay.runMain()

        val recreated = replay.attach()
        assertSame(replay.owner, recreated)
        assertTrue((recreated.finishState as RoastFinishState.Failed).message.contains("完成保存失敗"))
        assertEquals(RoastSessionStatus.STOPPED, recreated.session.snapshot().status)
        assertTrue(recreated.hasUnfinishedCompletion)
        assertFalse(recreated.restoreRunningSessionIfIdle(replay.journal.loadRunning()!!))
        assertTrue(recreated.hasUnfinishedCompletion)
        assertEquals(replay.drop, recreated.eventsState.single { it.type == RoastEventTypes.DROP })

        replay.finish(recreated)
        replay.io.runNext()
        replay.runMain()
        replay.assertCompleted(recreated)
        assertEquals(1, replay.journal.dropWriteCalls)
        assertEquals(2, replay.journal.finishCalls)
        replay.store.clear()
    }

    @Test
    fun syntheticLoadFailureAfterCommittedFinishReloadsWithoutFinishingAgain() {
        listOf(false, true).forEach { throws ->
            val replay = RetainedReplay()
            replay.drainSamples()
            replay.journal.failNextLoadWithNull = !throws
            replay.journal.throwNextLoad = throws
            replay.finish()
            replay.io.runNext()
            replay.runMain()
            replay.io.runNext()
            replay.runMain()

            val recreated = replay.attach()
            assertSame(replay.owner, recreated)
            assertTrue((recreated.finishState as RoastFinishState.Failed).message.contains("完成保存失敗"))
            assertTrue(recreated.hasUnfinishedCompletion)
            assertEquals(RoastSessionStatus.STOPPED, replay.journal.record!!.snapshot.status)

            // A second failed load must also remain retryable and never rerun finish.
            replay.journal.failNextLoadWithNull = true
            replay.finish(recreated)
            replay.io.runNext()
            replay.runMain()
            assertTrue(recreated.finishState is RoastFinishState.Failed)
            assertEquals(1, replay.journal.finishCalls)
            replay.finish(recreated)
            replay.io.runNext()
            replay.runMain()

            replay.assertCompleted(recreated)
            assertEquals(1, replay.journal.dropWriteCalls)
            assertEquals(1, replay.journal.finishCalls)
            replay.store.clear()
        }
    }

    @Test
    fun syntheticIncompleteCommittedRecordIsNotMistakenForSuccessfulRetry() {
        val replay = RetainedReplay()
        replay.drainSamples()
        replay.journal.failNextLoadWithNull = true
        replay.finish()
        replay.io.runNext()
        replay.runMain()
        replay.io.runNext()
        replay.runMain()

        val completeRecord = replay.journal.record!!
        replay.journal.record = completeRecord.copy(
            snapshot = completeRecord.snapshot.copy(samples = completeRecord.snapshot.samples.dropLast(1)),
        )
        val recreated = replay.attach()
        replay.finish(recreated)
        replay.io.runNext()
        replay.runMain()
        assertTrue((recreated.finishState as RoastFinishState.Failed).message.contains("內容不一致"))
        assertTrue(recreated.hasUnfinishedCompletion)
        assertEquals(1, replay.journal.finishCalls)

        // A later intact read may complete without a second write.
        replay.journal.record = completeRecord
        replay.finish(recreated)
        replay.io.runNext()
        replay.runMain()
        replay.assertCompleted(recreated)
        assertEquals(1, replay.journal.finishCalls)
        replay.store.clear()
    }

    @Test
    fun syntheticClearedOwnerDefersExecutorShutdownUntilCompletion() {
        val replay = RetainedReplay()
        replay.drainSamples()
        replay.finish()
        replay.io.runNext()
        replay.store.clear()
        assertFalse(replay.io.isShutdown)
        replay.runMain()
        replay.io.runNext()
        replay.runMain()

        replay.assertCompleted(replay.owner)
        assertTrue(replay.io.isShutdown)
        assertEquals(1, replay.journal.dropWriteCalls)
        assertEquals(1, replay.journal.finishCalls)
    }

    private data class Fixture(
        val sessionId: String,
        val beanName: String,
        val deviceName: String,
        val startTimeMillis: Long,
        val endTimeMillis: Long,
        val samples: List<RoastSessionSample>,
        val events: List<RoastEvent>,
    ) {
        companion object {
            fun read(): Fixture {
                val alog = requireNotNull(
                    Fixture::class.java.getResourceAsStream("/fixtures/2026-11-06-olomo-73949ba1.alog"),
                ).bufferedReader().use { it.readText() }
                fun scalar(key: String) = requireNotNull(
                    Regex("'$key': '([^']*)'").find(alog)?.groupValues?.get(1),
                ) { "Missing .alog field: $key" }
                fun number(key: String) = requireNotNull(
                    Regex("'$key': (\\d+)").find(alog)?.groupValues?.get(1)?.toLong(),
                ) { "Missing .alog field: $key" }
                fun series(key: String) = requireNotNull(
                    Regex("""'$key': \[([^\]]*)\]""").find(alog)?.groupValues?.get(1),
                ) { "Missing .alog series: $key" }
                    .split(',').map { it.trim().toDouble() }

                require("'id': 'channel-1', 'unit': '°C', 'semantic_role': 'BT'" in alog)
                require("'id': 'channel-2', 'unit': '°C', 'semantic_role': 'ET'" in alog)
                val timeSeconds = series("timex")
                val et = series("temp1")
                val bt = series("temp2")
                require(timeSeconds.size == et.size && et.size == bt.size)
                val start = number("start_time_ms")
                val samples = timeSeconds.indices.map { index ->
                    val elapsedMillis = kotlin.math.round(timeSeconds[index] * 1_000.0).toLong()
                    RoastSessionSample(
                        timestampMillis = start + elapsedMillis,
                        elapsedMillis = elapsedMillis,
                        readings = listOf(
                            RoastChannelReading("channel-1", bt[index], "°C"),
                            RoastChannelReading("channel-2", et[index], "°C"),
                        ),
                    )
                }
                val events = Regex(
                    "'id': '([^']+)', 'type_id': '([^']+)', 'display_name': '([^']+)', " +
                        "'timestamp_ms': (\\d+), 'elapsed_ms': (\\d+), 'note': (?:None|'[^']*'), " +
                        "'temperature_snapshot': (None|\\{[^}]*})",
                ).findAll(alog).map { match ->
                    val type = requireNotNull(RoastEventTypes.BUILT_IN.singleOrNull { it.id == match.groupValues[2] })
                    val temperatureText = match.groupValues[6]
                    val temperatures = if (temperatureText == "None") null else {
                        val values = Regex("'([^']+)': ([0-9.]+)").findAll(temperatureText)
                            .associate { it.groupValues[1] to it.groupValues[2].toDouble() }
                        RoastEventTemperatureSnapshot(values)
                    }
                    RoastEvent(
                        id = match.groupValues[1],
                        type = type,
                        timestampMillis = match.groupValues[4].toLong(),
                        elapsedMillis = match.groupValues[5].toLong(),
                        temperatureSnapshot = temperatures,
                    )
                }.toList()
                require(events.isNotEmpty()) { "No recorded events in .alog" }

                return Fixture(
                    sessionId = scalar("session_id"),
                    beanName = scalar("bean_name"),
                    deviceName = scalar("device_name"),
                    startTimeMillis = start,
                    endTimeMillis = number("end_time_ms"),
                    samples = samples,
                    events = events.sortedBy { it.elapsedMillis },
                )
            }
        }
    }

    private class Replay {
        val fixture = Fixture.read()
        private var nowMillis = fixture.startTimeMillis
        val session = RoastSession(RoastTimeSource { nowMillis })
        val events = RoastEventStore()
        val journal = TestJournal()
        val retryState = RoastCompletionRetryState()
        private val background = ArrayDeque<() -> Unit>()
        private val main = ArrayDeque<() -> Unit>()
        var state: RoastFinishState? = null
        var visibleEvents: List<RoastEvent> = emptyList()
        private val coordinator = RoastFinishCoordinator(
            session,
            events,
            journal,
            retryState,
            executeInBackground = { background.addLast(it) },
            executeOnMain = { main.addLast(it) },
        )

        init {
            val snapshot = session.start(
                RoastProfileMetadata("olomo", "fixture"),
                fixture.startTimeMillis,
                fixture.sessionId,
                fixture.beanName,
            )
            assertTrue(
                journal.begin(
                    RoastPersistedSession(
                        sessionId = fixture.sessionId,
                        beanName = fixture.beanName,
                        snapshot = snapshot,
                        device = RoastDeviceSnapshot(fixture.deviceName, null),
                        profileSnapshotJson = "{}",
                        channels = listOf(
                            RoastSessionChannelSnapshot("channel-1", "°C", RoastChannelSemanticRole.BT, ordinal = 0),
                            RoastSessionChannelSnapshot("channel-2", "°C", RoastChannelSemanticRole.ET, ordinal = 1),
                        ),
                    ),
                ).saved,
            )
        }

        fun playSamples(): List<RoastSessionSample> {
            val detector = ChargeTemperatureDropDetector("channel-1")
            return fixture.samples.mapNotNull { sample ->
                nowMillis = sample.timestampMillis
                val accepted = session.accept(RoastSample(sample.timestampMillis, sample.readings)).latestSample!!
                assertEquals(sample, accepted)
                assertTrue(journal.appendSample(fixture.sessionId, accepted).saved)
                detector.observe(accepted)
            }
        }

        fun restoreRecordedEvents(includeDrop: Boolean = true) {
            val beforeDrop = fixture.events.filterNot { it.type == RoastEventTypes.DROP }
            events.restore(if (includeDrop) fixture.events else beforeDrop)
            journal.seedEvents(beforeDrop)
        }

        fun finish(drop: RoastEvent) {
            finishAt(drop.timestampMillis, drop.temperatureSnapshot)
        }

        fun finishAt(timestampMillis: Long, temperatures: RoastEventTemperatureSnapshot?) {
            nowMillis = fixture.endTimeMillis
            coordinator.finish(
                timestampMillis,
                temperatures,
                { visibleEvents = it },
                { state = it },
            )
        }

        fun runBackground() = background.removeFirst().invoke()
        fun runMain() = main.removeFirst().invoke()
        fun hasPendingBackgroundWork() = background.isNotEmpty()
    }

    private class RetainedReplay {
        val fixture = Fixture.read()
        val drop = fixture.events.single { it.type == RoastEventTypes.DROP }
        val io = ControlledExecutor()
        private val main = ArrayDeque<() -> Unit>()
        val store = ViewModelStore()
        private val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                RoastSessionViewModel(io) { main.addLast(it) } as T
        }
        val owner = attach()
        val journal = TestJournal()

        init {
            val initial = RoastSession().start(
                RoastProfileMetadata("olomo", "fixture"),
                fixture.startTimeMillis,
                fixture.sessionId,
                fixture.beanName,
            )
            val persisted = RoastPersistedSession(
                sessionId = fixture.sessionId,
                beanName = fixture.beanName,
                snapshot = initial,
                device = RoastDeviceSnapshot(fixture.deviceName, null),
                profileSnapshotJson = "{}",
                channels = listOf(
                    RoastSessionChannelSnapshot("channel-1", "°C", RoastChannelSemanticRole.BT, ordinal = 0),
                    RoastSessionChannelSnapshot("channel-2", "°C", RoastChannelSemanticRole.ET, ordinal = 1),
                ),
            )
            assertTrue(journal.begin(persisted).saved)
            assertTrue(owner.restoreRunningSessionIfIdle(persisted))
            val beforeDrop = fixture.events.filterNot { it.type == RoastEventTypes.DROP }
            owner.eventStore.restore(beforeDrop)
            owner.eventsState = owner.eventStore.snapshot()
            journal.seedEvents(beforeDrop)
            fixture.samples.forEach { sample ->
                val accepted = owner.session.accept(RoastSample(sample.timestampMillis, sample.readings)).latestSample!!
                assertEquals(sample, accepted)
                owner.executeJournal { assertTrue(journal.appendSample(fixture.sessionId, accepted).saved) }
            }
        }

        fun attach(): RoastSessionViewModel = ViewModelProvider(store, factory)[RoastSessionViewModel::class.java]
        fun finish(viewModel: RoastSessionViewModel = owner) =
            viewModel.finish(journal, drop.timestampMillis, drop.temperatureSnapshot)
        fun drainSamples() = repeat(fixture.samples.size) { io.runNext() }
        fun runMain() = main.removeFirst().invoke()

        fun assertCompleted(viewModel: RoastSessionViewModel) {
            val saved = (viewModel.finishState as RoastFinishState.Completed).session
            assertEquals(fixture.samples, saved.snapshot.samples)
            assertEquals(fixture.events, saved.events)
            assertEquals(1, saved.events.count { it.type == RoastEventTypes.DROP })
            assertEquals(RoastSessionStatus.STOPPED, saved.snapshot.status)
            assertFalse(viewModel.hasUnfinishedCompletion)
        }
    }

    private class ControlledExecutor : AbstractExecutorService() {
        private val tasks = ArrayDeque<Runnable>()
        private var shutdown = false

        override fun execute(command: Runnable) {
            if (shutdown) throw RejectedExecutionException("synthetic closed executor")
            tasks.addLast(command)
        }

        fun runNext() = tasks.removeFirst().run()
        override fun shutdown() { shutdown = true }
        override fun shutdownNow(): MutableList<Runnable> {
            shutdown = true
            return tasks.toMutableList().also { tasks.clear() }
        }
        override fun isShutdown(): Boolean = shutdown
        override fun isTerminated(): Boolean = shutdown && tasks.isEmpty()
        override fun awaitTermination(timeout: Long, unit: TimeUnit): Boolean = isTerminated
    }

    private class TestJournal : RoastJournalRepository {
        var record: RoastPersistedSession? = null
        var failNextDropWrites = 0
        var throwNextDropWrite = false
        var failNextFinish = false
        var failNextLoadWithNull = false
        var throwNextLoad = false
        var dropWriteCalls = 0
        var finishCalls = 0

        override fun begin(session: RoastPersistedSession): RoastSessionSaveResult {
            record = session
            return saved(session.sessionId)
        }

        override fun appendSample(
            sessionId: String,
            sample: RoastSessionSample,
            debug: RoastSampleDebugSnapshot?,
        ): RoastSessionSaveResult {
            val current = requireNotNull(record)
            assertEquals(RoastSessionStatus.RUNNING, current.snapshot.status)
            record = current.copy(
                snapshot = current.snapshot.copy(
                    samples = current.snapshot.samples + sample,
                    elapsedMillis = sample.elapsedMillis,
                ),
            )
            return saved(sessionId)
        }

        fun seedEvents(events: List<RoastEvent>) {
            record = requireNotNull(record).copy(events = events)
        }

        override fun upsertEvent(sessionId: String, event: RoastEvent): RoastSessionSaveResult {
            if (event.type == RoastEventTypes.DROP) {
                dropWriteCalls++
                if (throwNextDropWrite) {
                    throwNextDropWrite = false
                    throw IllegalStateException("模擬例外")
                }
                if (failNextDropWrites > 0) {
                    failNextDropWrites--
                    return RoastSessionSaveResult(sessionId, false, "模擬寫入失敗")
                }
            }
            val current = requireNotNull(record)
            assertEquals(RoastSessionStatus.RUNNING, current.snapshot.status)
            record = current.copy(events = current.events.filterNot { it.id == event.id } + event)
            return saved(sessionId)
        }

        override fun finish(
            sessionId: String,
            stoppedSnapshot: RoastSessionSnapshot,
            expectedEvents: List<RoastEvent>,
        ): RoastSessionSaveResult {
            finishCalls++
            if (failNextFinish) {
                failNextFinish = false
                return RoastSessionSaveResult(sessionId, false, "模擬完成失敗")
            }
            val current = requireNotNull(record)
            assertEquals(RoastSessionStatus.RUNNING, current.snapshot.status)
            assertEquals(current.snapshot.samples, stoppedSnapshot.samples)
            assertTrue(stoppedSnapshot.elapsedMillis >= current.snapshot.samples.last().elapsedMillis)
            record = current.copy(snapshot = stoppedSnapshot, events = expectedEvents)
            return saved(sessionId)
        }

        override fun load(sessionId: String): RoastPersistedSession? {
            if (throwNextLoad) {
                throwNextLoad = false
                throw IllegalStateException("模擬讀取例外")
            }
            if (failNextLoadWithNull) {
                failNextLoadWithNull = false
                return null
            }
            return record?.takeIf { it.sessionId == sessionId }
        }
        override fun loadRunning(): RoastPersistedSession? = record?.takeIf { it.snapshot.status == RoastSessionStatus.RUNNING }
        override fun listCompleted(): List<RoastPersistedSession> =
            listOfNotNull(record?.takeIf { it.snapshot.status == RoastSessionStatus.STOPPED })

        private fun saved(sessionId: String) = RoastSessionSaveResult(sessionId, true)
    }
}
