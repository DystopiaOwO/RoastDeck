package uk.dystopiaowo.artisanmobile.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import uk.dystopiaowo.artisanmobile.roast.RoastRateOfRiseStatus
import uk.dystopiaowo.artisanmobile.roast.RoastRateOfRiseSeries
import uk.dystopiaowo.artisanmobile.roast.RoastSessionStatus
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanAction
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanActionEmphasis
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanSection
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanStatus
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanStatusKind
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanSurface
import uk.dystopiaowo.artisanmobile.ui.roast.RoastChart
import uk.dystopiaowo.artisanmobile.ui.theme.ArtisanTheme

@Composable
fun RoastHistoryScreen(
    state: RoastHistoryUiState,
    onBackToMonitor: () -> Unit,
    onReload: () -> Unit,
    onOpenSession: (String) -> Unit,
    onCloseDetail: () -> Unit,
) {
    val detail = state.detail
    if (detail != null) {
        RoastHistoryDetailScreen(
            detail = detail,
            onBack = onCloseDetail,
        )
        return
    }

    val colors = ArtisanTheme.colors
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(ArtisanTheme.tokens.spacing.screen),
            verticalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.section),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.compact),
            ) {
                ArtisanAction(
                    label = "返回監控",
                    onClick = onBackToMonitor,
                    emphasis = ArtisanActionEmphasis.SECONDARY,
                )
                ArtisanAction(
                    label = "重新整理",
                    onClick = onReload,
                    emphasis = ArtisanActionEmphasis.SECONDARY,
                )
            }
            ArtisanSection(
                title = "烘焙歷史",
            ) {
                if (state.loading) {
                    ArtisanStatus("正在載入歷史…", ArtisanStatusKind.INFO)
                } else if (state.sessions.isEmpty()) {
                    ArtisanStatus(
                        label = "目前沒有已保存的烘焙紀錄",
                        kind = ArtisanStatusKind.INFO,
                        detail = "完成一次烘焙後，紀錄會出現在這裡。",
                    )
                } else {
                    state.sessions.forEach { item ->
                        HistoryListRow(item = item, onClick = { onOpenSession(item.sessionId) })
                        Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.section))
                    }
                }
                state.errorMessage?.let { message ->
                    Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                    ArtisanStatus(message, ArtisanStatusKind.ERROR)
                }
            }
        }
    }
}

@Composable
private fun HistoryListRow(item: RoastHistoryListItem, onClick: () -> Unit) {
    ArtisanSurface {
        Column {
            Text(
                text = formatDateTime(item.startTimeMillis),
                color = ArtisanTheme.colors.textPrimary,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
            Text(
                text = "時長 ${elapsedLabel(item.durationMillis)} · 設定檔 ${item.profileId}",
                color = ArtisanTheme.colors.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "通道：${item.channelIds.joinToString("、") { historyChannelLabel(it) }.ifBlank { "—" }}",
                color = ArtisanTheme.colors.textSecondary,
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
            ArtisanAction("開啟紀錄", onClick, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun RoastHistoryDetailScreen(detail: RoastHistoryDetail, onBack: () -> Unit) {
    val record = detail.record
    val profile = requireNotNull(record.snapshot.profile)
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ArtisanTheme.colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(ArtisanTheme.tokens.spacing.screen),
            verticalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.section),
        ) {
            ArtisanAction("返回歷史清單", onBack, emphasis = ArtisanActionEmphasis.SECONDARY)
            ArtisanSection(
                title = "烘焙紀錄",
                supportingText = formatDateTime(requireNotNull(record.snapshot.startTimeMillis)),
            ) {
                ArtisanStatus("已完成", ArtisanStatusKind.CONNECTED, "時長 ${elapsedLabel(record.snapshot.elapsedMillis)}")
                Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                Text("工作階段 ID：${record.sessionId}", color = ArtisanTheme.colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                Text("設定檔：${profile.profileId}", color = ArtisanTheme.colors.textPrimary, style = MaterialTheme.typography.bodyMedium)
                Text("設定檔版本：${profile.profileVersion}", color = ArtisanTheme.colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                Text("通道：${record.channelMetadata.joinToString("、") { historyChannelLabel(it.channelId) }}", color = ArtisanTheme.colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
            }
            RoastChart(
                snapshot = record.snapshot,
                channels = detail.chartChannels,
                modifier = Modifier.fillMaxWidth(),
                title = "歷史溫度曲線",
            )
            RateOfRiseSummary(detail)
            EventSummary(record.events)
        }
    }
}

@Composable
private fun RateOfRiseSummary(detail: RoastHistoryDetail) {
    ArtisanSection(
        title = "RoR",
        supportingText = "單位 °C/min",
    ) {
        if (detail.rateOfRise.isEmpty()) {
            ArtisanStatus("沒有可重建的 RoR channel", ArtisanStatusKind.INFO)
        } else {
            detail.rateOfRise.forEach { series ->
                val latest = series.latest
                val value = latest?.rateCelsiusPerMinute
                val status = when (latest?.status) {
                    RoastRateOfRiseStatus.AVAILABLE -> "${formatRate(value)} °C/min"
                    RoastRateOfRiseStatus.WARM_UP -> "資料不足"
                    RoastRateOfRiseStatus.UNAVAILABLE -> "不可用：${latest.unavailableReason}"
                    null -> "沒有資料"
                }
                Text("${series.labelForHistory()}：$status", color = ArtisanTheme.colors.textPrimary, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
            }
        }
    }
}

@Composable
private fun EventSummary(events: List<uk.dystopiaowo.artisanmobile.roast.RoastEvent>) {
    ArtisanSection(
        title = "烘焙事件",
    ) {
        if (events.isEmpty()) {
            ArtisanStatus("這筆紀錄沒有保存事件", ArtisanStatusKind.INFO)
        } else {
            events.forEach { event ->
                Text(
                    text = "${elapsedLabel(event.elapsedMillis)} · ${event.type.displayName}",
                    color = ArtisanTheme.colors.textPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                )
                event.note?.let { note ->
                    Text(note, color = ArtisanTheme.colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
            }
        }
    }
}

private fun RoastRateOfRiseSeries.labelForHistory(): String = when (channelId.lowercase()) {
    "et", "environment", "environment-temperature", "environment_temperature" -> "環境溫度（ET）"
    "bt", "bean", "bean-temperature", "bean_temperature" -> "豆溫（BT）"
    else -> channelId
}

private fun historyChannelLabel(channelId: String): String = when (channelId.lowercase()) {
    "et", "environment", "environment-temperature", "environment_temperature" -> "環境溫度（ET）"
    "bt", "bean", "bean-temperature", "bean_temperature" -> "豆溫（BT）"
    else -> channelId
}

private fun formatDateTime(timeMillis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.TAIWAN).format(Date(timeMillis))

private fun elapsedLabel(elapsedMillis: Long): String {
    val totalSeconds = elapsedMillis.coerceAtLeast(0) / 1000
    return "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

private fun formatRate(value: Double?): String = value?.let { String.format(Locale.US, "%.1f", it) } ?: "—"
