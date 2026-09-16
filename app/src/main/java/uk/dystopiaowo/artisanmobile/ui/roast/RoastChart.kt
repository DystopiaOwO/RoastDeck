package uk.dystopiaowo.artisanmobile.ui.roast

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import uk.dystopiaowo.artisanmobile.roast.RoastSessionSnapshot
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanStatus
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanStatusKind
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanSurface
import uk.dystopiaowo.artisanmobile.ui.theme.ArtisanColors
import uk.dystopiaowo.artisanmobile.ui.theme.ArtisanTheme
import java.util.Locale
import kotlin.math.max

@Composable
fun RoastChart(
    snapshot: RoastSessionSnapshot,
    channels: List<RoastChartChannelDefinition>,
    modifier: Modifier = Modifier,
    title: String = "即時溫度曲線",
    supportingText: String = "以 Roast Session elapsed time 為 X 軸；缺值會保留時間軸並中斷該曲線。",
) {
    val model = remember(snapshot.samples, snapshot.elapsedMillis, channels) {
        RoastChartModelFactory.create(snapshot, channels)
    }
    val colors = ArtisanTheme.colors

    ArtisanSurface(modifier = modifier) {
        Text(
            text = title,
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
        Text(
            text = supportingText,
            color = colors.textSecondary,
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.section))

        if (model.series.isEmpty()) {
            ArtisanStatus(
                label = "目前 Profile 沒有可繪製的溫度 channel",
                kind = ArtisanStatusKind.INFO,
            )
        } else if (!model.hasValues) {
            ArtisanStatus(
                label = "等待標準化 sample",
                kind = ArtisanStatusKind.INFO,
                detail = "Session 已準備好，收到溫度資料後會在此更新曲線。",
            )
        } else {
            RoastChartLegend(model = model, colors = colors)
            Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
            RoastChartLatestValues(snapshot = snapshot, model = model)
            Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
            RoastChartPlot(model = model, colors = colors)
            Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
            Text(
                text = "溫度（°C）",
                color = colors.textSecondary,
                style = MaterialTheme.typography.labelSmall,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("00:00", color = colors.textSecondary, style = MaterialTheme.typography.labelSmall)
                Text(
                    elapsedLabel(model.elapsedMillis),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Text(
                text = "經過時間",
                color = colors.textSecondary,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun RoastChartLatestValues(
    snapshot: RoastSessionSnapshot,
    model: RoastChartModel,
) {
    val colors = ArtisanTheme.colors
    Text(
        text = "目前值 · elapsed ${elapsedLabel(snapshot.elapsedMillis)}",
        color = colors.textSecondary,
        style = MaterialTheme.typography.labelMedium,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.section),
    ) {
        model.series.forEach { series ->
            val value = snapshot.latestSample?.readings
                ?.firstOrNull { it.channelId == series.channelId }
                ?.value
            Text(
                text = "${series.label}：${value?.let { formatValueWithUnit(it, series.unit) } ?: "—"}",
                color = colors.textPrimary,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun RoastChartLegend(
    model: RoastChartModel,
    colors: ArtisanColors,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.section),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        model.series.forEachIndexed { index, series ->
            val color = colors.seriesColor(index)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(color, CircleShape),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = series.label,
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.labelMedium,
                )
                series.unit?.let { unit ->
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(unit, color = colors.textSecondary, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun RoastChartPlot(
    model: RoastChartModel,
    colors: ArtisanColors,
) {
    val values = model.series.flatMap { series -> series.points.mapNotNull { it.value } }
    val rawMin = values.minOrNull() ?: 0.0
    val rawMax = values.maxOrNull() ?: 1.0
    val rawRange = rawMax - rawMin
    val padding = if (rawRange == 0.0) max(1.0, kotlin.math.abs(rawMax) * 0.05) else rawRange * 0.1
    val minValue = rawMin - padding
    val maxValue = rawMax + padding
    val valueRange = (maxValue - minValue).coerceAtLeast(1.0)
    val xRange = model.elapsedMillis.coerceAtLeast(1).toDouble()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.padding(end = ArtisanTheme.tokens.spacing.compact),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(formatValue(maxValue), color = colors.textSecondary, style = MaterialTheme.typography.labelSmall)
            Text(formatValue(minValue), color = colors.textSecondary, style = MaterialTheme.typography.labelSmall)
        }
        Canvas(modifier = Modifier.weight(1f).height(220.dp)) {
            val plotLeft = 2.dp.toPx()
            val plotTop = 8.dp.toPx()
            val plotRight = size.width - 2.dp.toPx()
            val plotBottom = size.height - 8.dp.toPx()
            val plotWidth = (plotRight - plotLeft).coerceAtLeast(1f)
            val plotHeight = (plotBottom - plotTop).coerceAtLeast(1f)

            repeat(5) { gridIndex ->
                val fraction = gridIndex / 4f
                val y = plotTop + plotHeight * fraction
                drawLine(
                    color = colors.border,
                    start = Offset(plotLeft, y),
                    end = Offset(plotRight, y),
                    strokeWidth = 1.dp.toPx(),
                )
                val x = plotLeft + plotWidth * fraction
                drawLine(
                    color = colors.border,
                    start = Offset(x, plotTop),
                    end = Offset(x, plotBottom),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            drawLine(
                color = colors.textSecondary,
                start = Offset(plotLeft, plotTop),
                end = Offset(plotLeft, plotBottom),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color = colors.textSecondary,
                start = Offset(plotLeft, plotBottom),
                end = Offset(plotRight, plotBottom),
                strokeWidth = 1.dp.toPx(),
            )

            model.series.forEachIndexed { seriesIndex, series ->
                val color = colors.seriesColor(seriesIndex)
                var previous: Offset? = null
                series.points.forEach { point ->
                    val value = point.value
                    if (value == null) {
                        previous = null
                    } else {
                        val x = plotLeft + (point.elapsedMillis.coerceAtLeast(0) / xRange * plotWidth).toFloat()
                        val y = plotBottom - ((value - minValue) / valueRange * plotHeight).toFloat()
                        val current = Offset(x, y)
                        previous?.let { start ->
                            drawLine(
                                color = color,
                                start = start,
                                end = current,
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                        previous = current
                    }
                }
            }
        }
    }
}

private fun ArtisanColors.seriesColor(index: Int): Color = when (index % 2) {
    0 -> accent
    else -> info
}

private fun formatValue(value: Double): String = String.format(Locale.US, "%.0f", value)

private fun formatValueWithUnit(value: Double, unit: String?): String =
    String.format(Locale.US, "%.1f%s", value, unit.orEmpty())

private fun elapsedLabel(elapsedMillis: Long): String {
    val totalSeconds = elapsedMillis / 1000
    return "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
