package uk.dystopiaowo.artisanmobile.ui.history;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;

import org.junit.Test;

import uk.dystopiaowo.artisanmobile.roast.RoastChannelReading;
import uk.dystopiaowo.artisanmobile.roast.RoastEvent;
import uk.dystopiaowo.artisanmobile.roast.RoastEventTypes;
import uk.dystopiaowo.artisanmobile.roast.RoastProfileMetadata;
import uk.dystopiaowo.artisanmobile.roast.RoastSessionChannelMetadata;
import uk.dystopiaowo.artisanmobile.roast.RoastSessionRecord;
import uk.dystopiaowo.artisanmobile.roast.RoastSessionRepository;
import uk.dystopiaowo.artisanmobile.roast.RoastSessionSaveResult;
import uk.dystopiaowo.artisanmobile.roast.RoastSessionSample;
import uk.dystopiaowo.artisanmobile.roast.RoastSessionSnapshot;
import uk.dystopiaowo.artisanmobile.roast.RoastSessionStatus;

public class RoastHistoryViewModelTest {
    private static final Executor DIRECT_EXECUTOR = Runnable::run;

    @Test
    public void loadsSavedSessionsIntoListItems() {
        RoastSessionRecord record = record();
        RoastHistoryViewModel viewModel = new RoastHistoryViewModel(DIRECT_EXECUTOR);

        viewModel.bind(new InMemoryRepository(Collections.singletonList(record), null));

        assertEquals(1, viewModel.state().getSessions().size());
        assertEquals(record.getSessionId(), viewModel.state().getSessions().get(0).getSessionId());
        assertEquals(10_000L, viewModel.state().getSessions().get(0).getDurationMillis());
    }

    @Test
    public void exposesEmptyStateWhenRepositoryHasNoRecords() {
        RoastHistoryViewModel viewModel = new RoastHistoryViewModel(DIRECT_EXECUTOR);

        viewModel.bind(new InMemoryRepository(Collections.emptyList(), null));

        assertEquals(0, viewModel.state().getSessions().size());
        assertNull(viewModel.state().getErrorMessage());
    }

    @Test
    public void exposesReadFailureWithoutThrowing() {
        RoastHistoryViewModel viewModel = new RoastHistoryViewModel(DIRECT_EXECUTOR);

        viewModel.bind(new InMemoryRepository(Collections.emptyList(), new IllegalStateException("讀取失敗")));

        assertEquals("讀取失敗", viewModel.state().getErrorMessage());
        assertEquals(0, viewModel.state().getSessions().size());
    }

    @Test
    public void opensDetailAndRebuildsRateOfRiseAndEventsOffline() {
        RoastSessionRecord record = record();
        RoastHistoryViewModel viewModel = new RoastHistoryViewModel(DIRECT_EXECUTOR);
        viewModel.bind(new InMemoryRepository(Collections.singletonList(record), null));

        viewModel.openSession(record.getSessionId());

        assertNotNull(viewModel.state().getDetail());
        assertEquals(1, viewModel.state().getDetail().getRateOfRise().size());
        assertEquals(60.0, viewModel.state().getDetail().getRateOfRise().get(0).getPoints().get(1).getRateCelsiusPerMinute(), 0.0001);
        assertEquals(1, viewModel.state().getDetail().getRecord().getEvents().size());
    }

    @Test
    public void closesDetailWithoutChangingLoadedSessionList() {
        RoastSessionRecord record = record();
        RoastHistoryViewModel viewModel = new RoastHistoryViewModel(DIRECT_EXECUTOR);
        viewModel.bind(new InMemoryRepository(Collections.singletonList(record), null));
        viewModel.openSession(record.getSessionId());

        viewModel.closeDetail();

        assertNull(viewModel.state().getDetail());
        assertEquals(1, viewModel.state().getSessions().size());
    }

    private RoastSessionRecord record() {
        RoastSessionSnapshot snapshot = new RoastSessionSnapshot(
                RoastSessionStatus.STOPPED,
                new RoastProfileMetadata("profile-old", "revision-old"),
                1_000L,
                11_000L,
                10_000L,
                Arrays.asList(
                        new RoastSessionSample(
                                1_000L,
                                0L,
                                Collections.singletonList(new RoastChannelReading("et", 100.0, "°C", null))
                        ),
                        new RoastSessionSample(
                                2_000L,
                                1_000L,
                                Collections.singletonList(new RoastChannelReading("et", 101.0, "°C", null))
                        )
                )
        );
        return new RoastSessionRecord(
                "history-1",
                snapshot,
                Collections.singletonList(new RoastSessionChannelMetadata("et", "°C")),
                Collections.singletonList(new RoastEvent(
                        "event-1",
                        RoastEventTypes.CHARGE,
                        1_000L,
                        0L,
                        null,
                        "投豆"
                ))
        );
    }

    private static final class InMemoryRepository implements RoastSessionRepository {
        private final List<RoastSessionRecord> records;
        private final RuntimeException failure;

        private InMemoryRepository(List<RoastSessionRecord> records, RuntimeException failure) {
            this.records = records;
            this.failure = failure;
        }

        @Override
        public RoastSessionSaveResult save(RoastSessionRecord record) {
            return new RoastSessionSaveResult(record.getSessionId(), true, null);
        }

        @Override
        public RoastSessionRecord load(String sessionId) {
            if (failure != null) throw failure;
            return records.stream().filter(record -> record.getSessionId().equals(sessionId)).findFirst().orElse(null);
        }

        @Override
        public List<RoastSessionRecord> list() {
            if (failure != null) throw failure;
            return records;
        }
    }
}
