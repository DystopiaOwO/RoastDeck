package uk.dystopiaowo.artisanmobile.transport;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import uk.dystopiaowo.artisanmobile.domain.OlomoDevice;

public class OlomoDeviceFilterTest {
    @Test
    public void filtersSortsAndDeduplicatesOlomoNames() {
        List<OlomoDevice> result = OlomoDeviceFilter.INSTANCE.filter(
                Arrays.asList("OTHER", "OLOMO_Z", null, "OLOMO_A", "OLOMO_Z")
        );

        assertEquals(Arrays.asList("OLOMO_A", "OLOMO_Z"), result.stream().map(OlomoDevice::getName).toList());
    }
}
