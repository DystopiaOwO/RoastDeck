package uk.dystopiaowo.artisanmobile.transport

import uk.dystopiaowo.artisanmobile.domain.OlomoDevice

object OlomoDeviceFilter {
    private const val OLOMO_PREFIX = "OLOMO_"

    fun filter(names: Iterable<String?>): List<OlomoDevice> = names
        .filterNotNull()
        .filter { it.startsWith(OLOMO_PREFIX) }
        .distinct()
        .sorted()
        .map(::OlomoDevice)
}
