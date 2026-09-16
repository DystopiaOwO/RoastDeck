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
import uk.dystopiaowo.artisanmobile.ui.theme.ThemeMode

@Composable
fun RoastHistoryScreen(
    state: RoastHistoryUiState,
    onBackToMonitor: () -> Unit,
    onReload: () -> Unit,
    onOpenSession: (String) -> Unit,
    onCloseDetail: () -> Unit,
    themeMode: ThemeMode,
    onThemeModeSelected: (ThemeMode) -> Unit,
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
                    modifier = Modifier.weight(1f),
                )
                ArtisanAction(
                    label = "重新整理",
                    onClick = onReload,
                    emphasis = ArtisanActionEmphasis.SECONDARY,
                    modifier = Modifier.weight(1f),
                )
            }
            ArtisanSection(
                title = "烘焙歷史",
                supportingText = "離線查看已完成的 Roast Session；不需要連接烘豆機。",
            ) {
                if (state.loading) {
                    ArtisanStatus("正在載入歷史…", ArtisanStatusKind.INFO)
                } else if (state.sessions.isEmpty()) {
                    ArtisanStatus(
                        label = "目前沒有已保存的烘焙紀錄",
                        kind = ArtisanStatusKind.INFO,
                        detail = "完成一次烘焙 Session 後，紀錄會出現在這裡。",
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
            ThemeModePicker(themeMode = themeMode, onSelected = onThemeModeSelected)
            Text(
                text = "歷史資料只讀取保存的 Profile / channel snapshot；目前 Registry 或裝置狀態變更不會影響既有紀錄。",
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall,
            )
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
                text = "時長 ${elapsedLabel(item.durationMillis)} · Profile ${item.profileId}",
                color = ArtisanTheme.colors.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "Channels：${item.channelIds.joinToString("、").ifBlank { "—" }}",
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
                Text("Session ID：${record.sessionId}", color = ArtisanTheme.colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                Text("Profile：${profile.profileId}", color = ArtisanTheme.colors.textPrimary, style = MaterialTheme.typography.bodyMedium)
                Text("Profile revision：${profile.profileVersion}", color = ArtisanTheme.colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                Text("Channels：${record.channelMetadata.joinToString("、") { it.channelId }}", color = ArtisanTheme.colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
            }
            RoastChart(
                snapshot = record.snapshot,
                channels = detail.chartChannels,
                modifier = Modifier.fillMaxWidth(),
                title = "歷史溫度曲線",
                supportingText = "從保存的 sample 時間序列重建；不需要實機連線。",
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
        supportingText = "由保存的原始 samples 重新計算，單位 °C/min。",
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
        supportingText = "使用與 sample 相同的 Session timebase。",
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

@Composable
private fun ThemeModePicker(themeMode: ThemeMode, onSelected: (ThemeMode) -> Unit) {
    ArtisanSection(title = "顯示設定", supportingText = "歷史頁可使用一般模式或深色模式。") {
        Row(horizontalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.compact)) {
            ThemeMode.entries.forEach { mode ->
                ArtisanAction(
                    label = mode.displayName(),
                    onClick = { onSelected(mode) },
                    emphasis = if (mode == themeMode) ArtisanActionEmphasis.PRIMARY else ArtisanActionEmphasis.SECONDARY,
                )
            }
        }
    }
}

private fun RoastRateOfRiseSeries.labelForHistory(): String = when (channelId.lowercase()) {
    "et", "environment", "environment-temperature", "environment_temperature" -> "環境溫度（ET）"
    "bt", "bean", "bean-temperature", "bean_temperature" -> "豆溫（BT）"
    else -> channelId
}

private fun ThemeMode.displayName(): String = when (this) {
    ThemeMode.SYSTEM -> "跟隨系統"
    ThemeMode.LIGHT -> "淺色"
    ThemeMode.DARK -> "深色"
}

private fun formatDateTime(timeMillis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.TAIWAN).format(Date(timeMillis))

private fun elapsedLabel(elapsedMillis: Long): String {
    val totalSeconds = elapsedMillis.coerceAtLeast(0) / 1000
    return "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

private fun formatRate(value: Double?): String = value?.let { String.format(Locale.US, "%.1f", it) } ?: "—"
