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
        val nullMarkerIndices = mutableListOf<Int>()
        val segments = mutableListOf<List<RoastChartPoint>>()
        var currentSegment = mutableListOf<RoastChartPoint>()
        var inNullRun = false
        points.forEachIndexed { index, point ->
            if (point.value == null) {
                if (!inNullRun) {
                    nullMarkerIndices += index
                }
                if (currentSegment.isNotEmpty()) {
                    segments += currentSegment
                    currentSegment = mutableListOf()
                }
                inNullRun = true
            } else {
                currentSegment += point
                inNullRun = false
            }
        }
        if (currentSegment.isNotEmpty()) segments += currentSegment

        if (nullMarkerIndices.size >= maxPoints) {
            return downsampleWithManyGaps(points, nullMarkerIndices, maxPoints)
        }

        val budgets = allocateBudgets(
            sizes = segments.map(List<RoastChartPoint>::size),
            budget = maxPoints - nullMarkerIndices.size,
        )
        val sampledSegments = segments.mapIndexed { index, segment ->
            takeEvenly(segment, budgets[index])
        }

        val result = mutableListOf<RoastChartPoint>()
        var segmentIndex = 0
        var isInNullRun = false
        var hasStartedValidRun = false
        points.forEach { point ->
            if (point.value == null) {
                if (!isInNullRun) result += point
                isInNullRun = true
                hasStartedValidRun = false
            } else if (!hasStartedValidRun) {
                result += sampledSegments[segmentIndex++]
                isInNullRun = false
                hasStartedValidRun = true
            }
        }
        return result
    }

    /**
     * Keeps a compact representation when gaps alone would consume the whole
     * drawing budget. A chart still needs a valid value and a null marker to
     * communicate both the signal and its interruptions, while the endpoints
     * preserve the session time range.
     */
    private fun downsampleWithManyGaps(
        points: List<RoastChartPoint>,
        nullMarkerIndices: List<Int>,
        maxPoints: Int,
    ): List<RoastChartPoint> {
        val validIndices = points.indices.filter { points[it].value != null }
        if (validIndices.isEmpty()) return takeEvenly(points, maxPoints)

        val requiredIndices = linkedSetOf<Int>()
        requiredIndices += points.indices.first()
        requiredIndices += points.lastIndex
        if (requiredIndices.none { points[it].value != null }) {
            requiredIndices += validIndices.first()
        }
        if (requiredIndices.none { points[it].value == null }) {
            requiredIndices += nullMarkerIndices.first()
        }

        val selectedRequired = requiredIndices.take(maxPoints)
        val remainingBudget = maxPoints - selectedRequired.size
        val remainingIndices = points.indices.filterNot { it in selectedRequired }
        val sampledRemaining = takeEvenlyIndices(remainingIndices, remainingBudget)

        return (selectedRequired + sampledRemaining)
            .sorted()
            .map(points::get)
    }

    private fun allocateBudgets(sizes: List<Int>, budget: Int): List<Int> {
        if (sizes.isEmpty() || budget <= 0) return sizes.map { 0 }
        val allocations = IntArray(sizes.size)
        var remaining = budget

        val nonEmptySegments = sizes.indices.filter { sizes[it] > 0 }
        val initialCount = minOf(remaining, nonEmptySegments.size)
        takeEvenlyIndices(nonEmptySegments, initialCount).forEach { index ->
            allocations[index] = 1
        }
        remaining -= initialCount

        while (remaining > 0) {
            val expandableSegments = sizes.indices.filter {
                allocations[it] < sizes[it]
            }
            if (expandableSegments.isEmpty()) break

            val allocationCount = minOf(remaining, expandableSegments.size)
            takeEvenlyIndices(expandableSegments, allocationCount).forEach { index ->
                allocations[index]++
            }
            remaining -= allocationCount
        }
        return allocations.toList()
    }

    private fun takeEvenly(
        points: List<RoastChartPoint>,
        count: Int,
    ): List<RoastChartPoint> {
        if (count <= 0 || points.isEmpty()) return emptyList()
        if (points.size <= count) return points
        if (count == 1) return listOf(points.first())

        val lastIndex = points.lastIndex
        return List(count) { outputIndex ->
            val sourceIndex = (outputIndex.toDouble() * lastIndex / (count - 1))
                .toInt()
            points[sourceIndex]
        }
    }

    private fun takeEvenlyIndices(
        indices: List<Int>,
        count: Int,
    ): List<Int> {
        if (count <= 0 || indices.isEmpty()) return emptyList()
        if (indices.size <= count) return indices
        if (count == 1) return listOf(indices.first())

        val lastIndex = indices.lastIndex
        return List(count) { outputIndex ->
            val sourceIndex = (outputIndex.toDouble() * lastIndex / (count - 1))
                .toInt()
            indices[sourceIndex]
        }
    }
}
