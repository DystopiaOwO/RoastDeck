package uk.dystopiaowo.artisanmobile.transport

import uk.dystopiaowo.artisanmobile.domain.OlomoDevice

object OlomoDeviceFilter {
    private const val OLOMO_PREFIX = "OLOMO_"

    fun filter(devices: Iterable<OlomoDevice>): List<OlomoDevice> = devices
        .filter { it.name.startsWith(OLOMO_PREFIX) }
        .distinctBy { it.address }
        .sortedWith(compareBy<OlomoDevice> { it.name }.thenBy { it.address })
}
