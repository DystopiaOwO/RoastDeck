package uk.dystopiaowo.artisanmobile.transport;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import uk.dystopiaowo.artisanmobile.domain.OlomoDevice;

public class OlomoDeviceFilterTest {
    @Test
    public void filtersSortsAndDeduplicatesByStableAddress() {
        List<OlomoDevice> result = OlomoDeviceFilter.INSTANCE.filter(
                Arrays.asList(
                        new OlomoDevice("OTHER", "00:00:00:00:00:01"),
                        new OlomoDevice("OLOMO_Z", "00:00:00:00:00:02"),
                        new OlomoDevice("OLOMO_A", "00:00:00:00:00:03"),
                        new OlomoDevice("OLOMO_A", "00:00:00:00:00:04"),
                        new OlomoDevice("OLOMO_Z", "00:00:00:00:00:02")
                )
        );

        assertEquals(
                Arrays.asList("OLOMO_A", "OLOMO_A", "OLOMO_Z"),
                result.stream().map(OlomoDevice::getName).toList()
        );
        assertEquals(
                Arrays.asList("00:00:00:00:00:03", "00:00:00:00:00:04", "00:00:00:00:00:02"),
                result.stream().map(OlomoDevice::getAddress).toList()
        );
    }
}
