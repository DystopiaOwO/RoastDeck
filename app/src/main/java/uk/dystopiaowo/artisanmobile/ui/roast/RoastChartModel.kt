package uk.dystopiaowo.artisanmobile.ui.roast

import uk.dystopiaowo.artisanmobile.roast.RoastSessionSnapshot

/**
 * Presentation mapping supplied by the active Profile / Session owner.
 * The chart never infers ET / BT from a device channel position.
 */
data class RoastChartChannelDefinition @JvmOverloads constructor(
    val channelId: String,
    val label: String,
    val unit: String? = null,
) {
    init {
        require(channelId.isNotBlank()) { "channelId must not be blank" }
        require(label.isNotBlank()) { "label must not be blank" }
    }
}

data class RoastChartPoint(
    val elapsedMillis: Long,
    val value: Double?,
)

data class RoastChartSeries(
    val channelId: String,
    val label: String,
    val unit: String?,
    val points: List<RoastChartPoint>,
)

data class RoastChartModel(
    val elapsedMillis: Long,
    val sampleCount: Int,
    val series: List<RoastChartSeries>,
) {
    val hasValues: Boolean
        get() = series.any { series -> series.points.any { it.value != null } }
}

/**
 * Converts the immutable Session snapshot to a small, draw-ready model.
 * Missing readings remain null points, so the x-axis still follows the full
 * session timeline and a timeout creates a visible line break instead of a
 * crash or a fabricated value.
 */
object RoastChartModelFactory {
    const val DEFAULT_MAX_POINTS = 600

    @JvmOverloads
    fun create(
        snapshot: RoastSessionSnapshot,
        channels: List<RoastChartChannelDefinition>,
        maxPoints: Int = DEFAULT_MAX_POINTS,
    ): RoastChartModel {
        require(maxPoints > 0) { "maxPoints must be positive" }

        val elapsedMillis = maxOf(
            snapshot.elapsedMillis,
            snapshot.samples.maxOfOrNull { it.elapsedMillis } ?: 0L,
        )
        val series = channels.map { definition ->
            val points = snapshot.samples.map { sample ->
                RoastChartPoint(
                    elapsedMillis = sample.elapsedMillis,
                    value = sample.readings.firstOrNull {
                        it.channelId == definition.channelId
                    }?.value,
                )
            }
            RoastChartSeries(
                channelId = definition.channelId,
                label = definition.label,
                unit = definition.unit,
                points = downsample(points, maxPoints),
            )
        }
        return RoastChartModel(
            elapsedMillis = elapsedMillis.coerceAtLeast(0),
            sampleCount = snapshot.samples.size,
            series = series,
        )
    }

    private fun downsample(
        points: List<RoastChartPoint>,
        maxPoints: Int,
    ): List<RoastChartPoint> {
        if (points.size <= maxPoints) return points
        if (maxPoints == 1) return listOf(points.last())

        val lastIndex = points.lastIndex
        return List(maxPoints) { outputIndex ->
            val sourceIndex = (outputIndex.toDouble() * lastIndex / (maxPoints - 1))
                .toInt()
            points[sourceIndex]
        }
    }
}
