package uk.dystopiaowo.artisanmobile.ui.app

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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import uk.dystopiaowo.artisanmobile.roast.RoastChannelSemanticRole
import uk.dystopiaowo.artisanmobile.roast.RoastEvent
import uk.dystopiaowo.artisanmobile.roast.RoastPersistedSession
import uk.dystopiaowo.artisanmobile.roast.RoastRateOfRiseSeries
import uk.dystopiaowo.artisanmobile.roast.RoastRateOfRiseStatus
import uk.dystopiaowo.artisanmobile.roast.RoastSessionSnapshot
import uk.dystopiaowo.artisanmobile.roast.RoastSessionStatus
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanAction
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanActionEmphasis
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanDebugValue
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanMetric
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanSection
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanStatus
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanStatusKind
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanSurface
import uk.dystopiaowo.artisanmobile.ui.monitor.MonitorConnectionUiState
import uk.dystopiaowo.artisanmobile.ui.monitor.MonitorUiState
import uk.dystopiaowo.artisanmobile.ui.roast.RoastChart
import uk.dystopiaowo.artisanmobile.ui.roast.RoastChartChannelDefinition
import uk.dystopiaowo.artisanmobile.ui.theme.ArtisanTheme

enum class ArtisanAppScreen {
    HOME,
    DEVICE_MONITOR,
    ROAST_PREP,
    ROAST_WORKSPACE,
    ROAST_COMPLETE,
    HISTORY_LIST,
    HISTORY_DETAIL,
    SETTINGS,
}

@Composable
fun HomeScreen(
    session: RoastSessionSnapshot,
    activeProfileName: String,
    deviceName: String?,
    recoveryNotice: String?,
    onRoast: () -> Unit,
    onDeviceMonitor: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
) {
    AppPage {
        ArtisanSection(
            title = "Artisan Mobile",
            supportingText = "烘焙、設備與歷史分開管理；主選單只保留工作入口。",
        ) {
            ArtisanStatus(
                label = session.status.homeLabel(),
                kind = session.status.statusKind(),
                detail = when (session.status) {
                    RoastSessionStatus.RUNNING -> session.beanName?.let { "$it · ${elapsedLabel(session.elapsedMillis)}" }
                    RoastSessionStatus.STOPPED -> session.beanName
                    RoastSessionStatus.IDLE -> "Profile：$activeProfileName"
                },
            )
            recoveryNotice?.let {
                Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                ArtisanStatus(it, ArtisanStatusKind.WARNING)
            }
            Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.section))
            ArtisanAction(
                label = if (session.status == RoastSessionStatus.RUNNING) "繼續烘焙" else "開始烘焙",
                onClick = onRoast,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        ArtisanSection("功能", "依工作目的進入，不在首頁堆疊完整資料") {
            ArtisanAction(
                "設備監控",
                onDeviceMonitor,
                modifier = Modifier.fillMaxWidth(),
                emphasis = ArtisanActionEmphasis.SECONDARY,
            )
            Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
            ArtisanAction(
                "烘焙歷史",
                onHistory,
                modifier = Modifier.fillMaxWidth(),
                emphasis = ArtisanActionEmphasis.SECONDARY,
            )
            Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
            ArtisanAction(
                "設定檔與顯示設定",
                onSettings,
                modifier = Modifier.fillMaxWidth(),
                emphasis = ArtisanActionEmphasis.SECONDARY,
            )
        }

        ArtisanSurface {
            Text("目前設備", color = ArtisanTheme.colors.textSecondary, style = MaterialTheme.typography.labelLarge)
            Text(deviceName ?: "尚未選擇", color = ArtisanTheme.colors.textPrimary, style = MaterialTheme.typography.titleMedium)
            Text("Profile：$activeProfileName", color = ArtisanTheme.colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun RoastPrepScreen(
    beanName: String,
    monitor: MonitorUiState,
    onBeanNameChanged: (String) -> Unit,
    onBack: () -> Unit,
    onStart: () -> Unit,
) {
    AppPage {
        ArtisanAction("返回主選單", onBack, emphasis = ArtisanActionEmphasis.SECONDARY)
        ArtisanSection(
            title = "烘焙準備",
            supportingText = "豆子名稱會成為這次 Session 的持久化 metadata。",
        ) {
            OutlinedTextField(
                value = beanName,
                onValueChange = onBeanNameChanged,
                label = { Text("豆子名稱") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        ArtisanSection("目前設備", "開始前確認 Profile 與連線狀態") {
            ArtisanStatus(
                monitor.connectionState.connectionLabel(),
                monitor.connectionState.statusKind(),
                monitor.selectedDeviceName ?: "尚未選擇設備",
            )
            Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
            Text("Profile：${monitor.profileName}", color = ArtisanTheme.colors.textPrimary)
            monitor.selectedDeviceAddress?.let {
                Text(it, color = ArtisanTheme.colors.textSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        ArtisanAction(
            label = "開始烘焙",
            onClick = onStart,
            enabled = beanName.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun RoastWorkspaceScreen(
    session: RoastSessionSnapshot,
    chartChannels: List<RoastChartChannelDefinition>,
    rates: List<RoastRateOfRiseSeries>,
    events: List<RoastEvent>,
    customEventName: String,
    onCustomEventNameChanged: (String) -> Unit,
    onBackToHome: () -> Unit,
    onCharge: () -> Unit,
    onFirstCrackStart: () -> Unit,
    onFirstCrackEnd: () -> Unit,
    onDrop: () -> Unit,
    onCustomEvent: () -> Unit,
    onStop: () -> Unit,
    stopEnabled: Boolean = session.status == RoastSessionStatus.RUNNING,
    stopLabel: String = "停止烘焙",
) {
    AppPage {
        ArtisanAction("返回主選單", onBackToHome, emphasis = ArtisanActionEmphasis.SECONDARY)

        ArtisanSection("烘焙狀態") {
            ArtisanStatus(
                label = if (session.status == RoastSessionStatus.RUNNING) "烘焙進行中" else "Session 狀態：${session.status}",
                kind = if (session.status == RoastSessionStatus.RUNNING) ArtisanStatusKind.CONNECTED else ArtisanStatusKind.WARNING,
                detail = session.beanName,
            )
        }

        ArtisanSection("經過時間") {
            ArtisanMetric("Elapsed", elapsedLabel(session.elapsedMillis), modifier = Modifier.fillMaxWidth())
        }

        PrimaryChannelMetrics(session, chartChannels)

        RoastChart(
            snapshot = session,
            channels = chartChannels,
            modifier = Modifier.fillMaxWidth(),
            title = "烘焙溫度曲線",
            supportingText = "主要溫度 channel；缺值保留時間軸並中斷曲線。",
        )

        RateOfRiseSection(rates)

        ArtisanSection(
            title = "烘焙事件",
            supportingText = "目前記錄 App Session timebase；不推測烘豆機硬體計時器。",
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.compact),
            ) {
                ArtisanAction("投豆", onCharge, modifier = Modifier.weight(1f))
                ArtisanAction("一爆開始", onFirstCrackStart, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.compact),
            ) {
                ArtisanAction("一爆結束", onFirstCrackEnd, modifier = Modifier.weight(1f))
                ArtisanAction("出豆", onDrop, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
            OutlinedTextField(
                value = customEventName,
                onValueChange = onCustomEventNameChanged,
                label = { Text("自訂事件") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            ArtisanAction(
                "加入自訂事件",
                onCustomEvent,
                enabled = customEventName.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                emphasis = ArtisanActionEmphasis.SECONDARY,
            )
            EventList(events)
        }

        OtherChannelAndErrorDetails(session, chartChannels)

        ArtisanSection("操作", "Android Back / 返回主選單不會停止 Session") {
            ArtisanAction(
                stopLabel,
                onStop,
                modifier = Modifier.fillMaxWidth(),
                emphasis = ArtisanActionEmphasis.SECONDARY,
                enabled = stopEnabled,
            )
        }
    }
}

@Composable
fun RoastCompleteScreen(
    session: RoastPersistedSession,
    chartChannels: List<RoastChartChannelDefinition>,
    rates: List<RoastRateOfRiseSeries>,
    exportNotice: String?,
    onBackHome: () -> Unit,
    onSaveLocal: () -> Unit,
    onSaveDrive: () -> Unit,
    onShare: () -> Unit,
) {
    AppPage {
        ArtisanAction("返回主選單", onBackHome, emphasis = ArtisanActionEmphasis.SECONDARY)
        ArtisanSection("烘焙完成", "${session.beanName} · ${elapsedLabel(session.snapshot.elapsedMillis)}") {
            ArtisanStatus("STOPPED", ArtisanStatusKind.CONNECTED, session.sessionId)
            Text(
                "Profile：${requireNotNull(session.snapshot.profile).profileId}",
                color = ArtisanTheme.colors.textPrimary,
            )
        }
        PrimaryChannelMetrics(session.snapshot, chartChannels)
        RoastChart(
            snapshot = session.snapshot,
            channels = chartChannels,
            modifier = Modifier.fillMaxWidth(),
            title = "完成曲線",
            supportingText = "由本機保存的完整 sample timeline 呈現。",
        )
        RateOfRiseSection(rates)
        ArtisanSection("烘焙事件") { EventList(session.events) }
        SessionDetailSection(session)

        if (session.snapshot.status == RoastSessionStatus.STOPPED) {
            ArtisanSection(
                title = ".alog 匯出與分享",
                supportingText = "只有按下按鈕才建立真正 Artisan .alog；不會自動產生或上傳。",
            ) {
                ArtisanAction("保存到本機", onSaveLocal, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                ArtisanAction(
                    "保存到 Google Drive / 文件資料夾",
                    onSaveDrive,
                    modifier = Modifier.fillMaxWidth(),
                    emphasis = ArtisanActionEmphasis.SECONDARY,
                )
                Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                ArtisanAction(
                    "分享 .alog",
                    onShare,
                    modifier = Modifier.fillMaxWidth(),
                    emphasis = ArtisanActionEmphasis.SECONDARY,
                )
                exportNotice?.let {
                    Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                    ArtisanStatus(it, ArtisanStatusKind.INFO)
                }
            }
        }
    }
}

@Composable
fun HistoryListScreen(
    sessions: List<RoastPersistedSession>,
    loading: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onReload: () -> Unit,
    onOpen: (String) -> Unit,
) {
    AppPage {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.compact),
        ) {
            ArtisanAction(
                "返回主選單",
                onBack,
                modifier = Modifier.weight(1f),
                emphasis = ArtisanActionEmphasis.SECONDARY,
            )
            ArtisanAction(
                "重新整理",
                onReload,
                modifier = Modifier.weight(1f),
                emphasis = ArtisanActionEmphasis.SECONDARY,
            )
        }
        ArtisanSection("烘焙歷史", "清單只保留摘要；完整資料進入詳細頁查看。") {
            when {
                loading -> ArtisanStatus("正在載入…", ArtisanStatusKind.INFO)
                errorMessage != null -> ArtisanStatus(errorMessage, ArtisanStatusKind.ERROR)
                sessions.isEmpty() -> ArtisanStatus("目前沒有完成的烘焙紀錄", ArtisanStatusKind.INFO)
                else -> sessions.forEach { session ->
                    ArtisanSurface(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            formatDateTime(requireNotNull(session.snapshot.startTimeMillis)),
                            color = ArtisanTheme.colors.textPrimary,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            "${session.beanName} · ${elapsedLabel(session.snapshot.elapsedMillis)}",
                            color = ArtisanTheme.colors.textPrimary,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            "Profile：${requireNotNull(session.snapshot.profile).profileId}",
                            color = ArtisanTheme.colors.textSecondary,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                        ArtisanAction(
                            "查看詳細資料",
                            { onOpen(session.sessionId) },
                            modifier = Modifier.fillMaxWidth(),
                            emphasis = ArtisanActionEmphasis.SECONDARY,
                        )
                    }
                    Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                }
            }
        }
    }
}

@Composable
fun HistoryDetailScreen(
    session: RoastPersistedSession,
    chartChannels: List<RoastChartChannelDefinition>,
    rates: List<RoastRateOfRiseSeries>,
    exportNotice: String?,
    onBack: () -> Unit,
    onSaveLocal: () -> Unit,
    onSaveDrive: () -> Unit,
    onShare: () -> Unit,
) {
    AppPage {
        ArtisanAction("返回歷史清單", onBack, emphasis = ArtisanActionEmphasis.SECONDARY)
        ArtisanSection(
            "歷史詳細資料",
            "${formatDateTime(requireNotNull(session.snapshot.startTimeMillis))} · ${session.beanName}",
        ) {
            ArtisanStatus("已完成", ArtisanStatusKind.CONNECTED, elapsedLabel(session.snapshot.elapsedMillis))
        }
        RoastChart(
            session.snapshot,
            chartChannels,
            modifier = Modifier.fillMaxWidth(),
            title = "歷史溫度曲線",
            supportingText = "直接從 SQLite 保存的 sample / reading 重建，不需要設備連線。",
        )
        PrimaryChannelMetrics(session.snapshot, chartChannels)
        OtherChannelAndErrorDetails(session.snapshot, chartChannels)
        RateOfRiseSection(rates)
        ArtisanSection("烘焙事件") { EventList(session.events) }
        SessionDetailSection(session)
        ArtisanSection(
            ".alog 匯出與分享",
            "歷史清單不放匯出按鈕；只有詳細頁可由使用者主動建立檔案。",
        ) {
            ArtisanAction("保存到本機", onSaveLocal, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
            ArtisanAction(
                "保存到 Google Drive / 文件資料夾",
                onSaveDrive,
                modifier = Modifier.fillMaxWidth(),
                emphasis = ArtisanActionEmphasis.SECONDARY,
            )
            Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
            ArtisanAction(
                "分享 .alog",
                onShare,
                modifier = Modifier.fillMaxWidth(),
                emphasis = ArtisanActionEmphasis.SECONDARY,
            )
            exportNotice?.let {
                Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                ArtisanStatus(it, ArtisanStatusKind.INFO)
            }
        }
    }
}

@Composable
private fun PrimaryChannelMetrics(
    session: RoastSessionSnapshot,
    chartChannels: List<RoastChartChannelDefinition>,
) {
    ArtisanSection("主要通道", "BT / ET 或 Session 啟動時保存的主要 channel") {
        val latest = session.latestSample
        if (chartChannels.isEmpty()) {
            ArtisanStatus("尚未設定主要通道", ArtisanStatusKind.WARNING)
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.section),
            ) {
                chartChannels.take(2).forEach { channel ->
                    val reading = latest?.readings?.firstOrNull { it.channelId == channel.channelId }
                    ArtisanMetric(
                        label = channel.label,
                        value = reading?.value?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                        unit = reading?.unit ?: channel.unit,
                        detail = reading?.error,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun OtherChannelAndErrorDetails(
    session: RoastSessionSnapshot,
    chartChannels: List<RoastChartChannelDefinition>,
) {
    val primaryIds = chartChannels.map { it.channelId }.toSet()
    val latest = session.latestSample
    val others = latest?.readings?.filterNot { it.channelId in primaryIds }.orEmpty()
    val errors = latest?.readings?.filter { it.error != null }.orEmpty()
    if (others.isEmpty() && errors.isEmpty()) return

    ArtisanSection("其他通道與錯誤", "第二層資料：不從手機版刪除，只降低視覺優先度。") {
        others.forEach { reading ->
            ArtisanDebugValue(
                reading.channelId,
                "${reading.value?.let { String.format(Locale.US, "%.1f", it) } ?: "—"}${reading.unit?.let { " $it" }.orEmpty()} · raw ${reading.rawValue ?: "—"}",
            )
        }
        errors.forEach { reading ->
            ArtisanStatus(reading.channelId, ArtisanStatusKind.ERROR, reading.error)
        }
    }
}

@Composable
private fun RateOfRiseSection(rates: List<RoastRateOfRiseSeries>) {
    ArtisanSection("RoR", "由保存／即時 samples 使用同一 ART-11 calculator 計算，單位 °C/min。") {
        if (rates.isEmpty()) {
            ArtisanStatus("尚無 RoR channel", ArtisanStatusKind.INFO)
        } else {
            rates.forEach { series ->
                val latest = series.latest
                val label = when (latest?.status) {
                    RoastRateOfRiseStatus.AVAILABLE -> "${String.format(Locale.US, "%.1f", latest.rateCelsiusPerMinute)} °C/min"
                    RoastRateOfRiseStatus.WARM_UP -> "資料不足"
                    RoastRateOfRiseStatus.UNAVAILABLE -> "不可用：${latest.unavailableReason}"
                    null -> "尚無資料"
                }
                ArtisanDebugValue(series.channelId, label)
            }
        }
    }
}

@Composable
private fun EventList(events: List<RoastEvent>) {
    if (events.isEmpty()) {
        Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
        ArtisanStatus("尚無事件", ArtisanStatusKind.INFO)
        return
    }
    Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
    events.forEach { event ->
        ArtisanSurface(modifier = Modifier.fillMaxWidth()) {
            Text(
                "${elapsedLabel(event.elapsedMillis)} · ${event.type.displayName}",
                color = ArtisanTheme.colors.textPrimary,
                style = MaterialTheme.typography.bodyLarge,
            )
            event.note?.let {
                Text(it, color = ArtisanTheme.colors.textSecondary, style = MaterialTheme.typography.bodySmall)
            }
            event.temperatureSnapshot?.values?.toSortedMap()?.forEach { (channel, value) ->
                ArtisanDebugValue(channel, String.format(Locale.US, "%.1f °C", value))
            }
        }
        Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
    }
}

@Composable
private fun SessionDetailSection(session: RoastPersistedSession) {
    ArtisanSection("詳細資料", "第三層：完整 Profile / channel snapshot 與裝置身份仍可取得。") {
        ArtisanDebugValue("Session ID", session.sessionId)
        ArtisanDebugValue("Bean", session.beanName)
        ArtisanDebugValue("Device", session.device.name ?: "—")
        ArtisanDebugValue("Address", session.device.address ?: "—")
        ArtisanDebugValue("Profile", requireNotNull(session.snapshot.profile).profileId)
        ArtisanDebugValue("Revision", requireNotNull(session.snapshot.profile).profileVersion)
        ArtisanDebugValue("Profile JSON", session.profileSnapshotJson)
        session.channels.sortedBy { it.ordinal }.forEach { channel ->
            ArtisanDebugValue(
                channel.channelId,
                "${channel.semanticRole} · ${channel.unit ?: "—"}${if (channel.primary) " · primary" else ""}",
            )
        }
        ArtisanDebugValue("Samples", session.snapshot.samples.size.toString())
        ArtisanDebugValue("Events", session.events.size.toString())
        session.snapshot.latestSample?.readings?.forEach { reading ->
            ArtisanDebugValue("Raw ${reading.channelId}", reading.rawValue?.toString() ?: "—")
        }
    }
}

@Composable
private fun AppPage(content: @Composable () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = ArtisanTheme.colors.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(ArtisanTheme.tokens.spacing.screen),
            verticalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.section),
        ) {
            content()
        }
    }
}

fun chartDefinitions(session: RoastPersistedSession): List<RoastChartChannelDefinition> {
    val preferred = session.channels.filter {
        it.semanticRole == RoastChannelSemanticRole.BT || it.semanticRole == RoastChannelSemanticRole.ET || it.primary
    }
    val selected = (preferred.ifEmpty { session.channels }).distinctBy { it.channelId }.take(2)
    return selected.map { channel ->
        RoastChartChannelDefinition(
            channelId = channel.channelId,
            label = when (channel.semanticRole) {
                RoastChannelSemanticRole.BT -> "豆溫（BT）"
                RoastChannelSemanticRole.ET -> "環境溫度（ET）"
                RoastChannelSemanticRole.OTHER -> channel.channelId
            },
            unit = channel.unit,
        )
    }
}

private fun RoastSessionStatus.homeLabel(): String = when (this) {
    RoastSessionStatus.IDLE -> "目前沒有進行中的烘焙"
    RoastSessionStatus.RUNNING -> "烘焙進行中"
    RoastSessionStatus.STOPPED -> "上一鍋已完成"
}

private fun RoastSessionStatus.statusKind(): ArtisanStatusKind = when (this) {
    RoastSessionStatus.IDLE -> ArtisanStatusKind.INFO
    RoastSessionStatus.RUNNING -> ArtisanStatusKind.CONNECTED
    RoastSessionStatus.STOPPED -> ArtisanStatusKind.DISCONNECTED
}

private fun MonitorConnectionUiState.connectionLabel(): String = when (this) {
    MonitorConnectionUiState.CONNECTED -> "已連線"
    MonitorConnectionUiState.CONNECTING -> "連線中"
    MonitorConnectionUiState.ERROR -> "連線錯誤"
    MonitorConnectionUiState.DISCONNECTED -> "未連線"
}

private fun MonitorConnectionUiState.statusKind(): ArtisanStatusKind = when (this) {
    MonitorConnectionUiState.CONNECTED -> ArtisanStatusKind.CONNECTED
    MonitorConnectionUiState.CONNECTING -> ArtisanStatusKind.WARNING
    MonitorConnectionUiState.ERROR -> ArtisanStatusKind.ERROR
    MonitorConnectionUiState.DISCONNECTED -> ArtisanStatusKind.DISCONNECTED
}

private fun elapsedLabel(elapsedMillis: Long): String {
    val totalSeconds = elapsedMillis.coerceAtLeast(0) / 1000
    return "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

private fun formatDateTime(timeMillis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.TAIWAN).format(Date(timeMillis))
