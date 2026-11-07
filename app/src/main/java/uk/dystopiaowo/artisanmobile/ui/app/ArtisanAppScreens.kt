package uk.dystopiaowo.artisanmobile.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import uk.dystopiaowo.artisanmobile.roast.RoastChannelSemanticRole
import uk.dystopiaowo.artisanmobile.roast.RoastEvent
import uk.dystopiaowo.artisanmobile.roast.RoastEventTypes
import uk.dystopiaowo.artisanmobile.roast.RoastPersistedSession
import uk.dystopiaowo.artisanmobile.roast.RoastRateOfRiseSeries
import uk.dystopiaowo.artisanmobile.roast.RoastRateOfRiseStatus
import uk.dystopiaowo.artisanmobile.roast.RoastSessionSnapshot
import uk.dystopiaowo.artisanmobile.roast.RoastSessionStatus
import uk.dystopiaowo.artisanmobile.profile.defaultChannelSemanticRole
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
    completionPending: Boolean = false,
    completionSaving: Boolean = false,
    onRoast: () -> Unit,
    onDeviceMonitor: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
) {
    AppPage {
        ArtisanSection(
            title = "Artisan Mobile",
        ) {
            ArtisanStatus(
                label = session.status.homeLabel(),
                kind = session.status.statusKind(),
                detail = when (session.status) {
                    RoastSessionStatus.RUNNING -> session.beanName?.let { "$it · ${elapsedLabel(session.elapsedMillis)}" }
                    RoastSessionStatus.STOPPED -> session.beanName
                    RoastSessionStatus.IDLE -> "設定檔：$activeProfileName"
                },
            )
            recoveryNotice?.let {
                Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                ArtisanStatus(it, ArtisanStatusKind.WARNING)
            }
        }

        ArtisanSurface(modifier = Modifier.fillMaxWidth()) {
            Text("目前設備", color = ArtisanTheme.colors.textSecondary, style = MaterialTheme.typography.labelLarge)
            Text(deviceName ?: "尚未選擇", color = ArtisanTheme.colors.textPrimary, style = MaterialTheme.typography.titleMedium)
            Text("設定檔：$activeProfileName", color = ArtisanTheme.colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
        }

        ArtisanAction(
            label = when {
                completionSaving -> "查看保存進度"
                completionPending -> "返回重試保存"
                session.status == RoastSessionStatus.RUNNING -> "繼續烘焙"
                else -> "開始烘焙"
            },
            onClick = onRoast,
            modifier = Modifier.fillMaxWidth(),
        )

        ArtisanSection("功能") {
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
    }
}

@Composable
fun RoastPrepScreen(
    beanName: String,
    monitor: MonitorUiState,
    onBeanNameChanged: (String) -> Unit,
    onBack: () -> Unit,
    onDeviceMonitor: () -> Unit,
    onStart: () -> Unit,
) {
    AppPage {
        ArtisanAction("返回主選單", onBack, emphasis = ArtisanActionEmphasis.SECONDARY)
        ArtisanSection(
            title = "烘焙準備",
        ) {
            OutlinedTextField(
                value = beanName,
                onValueChange = onBeanNameChanged,
                label = { Text("豆子名稱") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        ArtisanSection("目前設備") {
            ArtisanStatus(
                monitor.connectionState.connectionLabel(),
                monitor.connectionState.statusKind(),
                monitor.selectedDeviceName ?: "尚未選擇設備",
            )
            Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
            Text("設定檔：${monitor.profileName}", color = ArtisanTheme.colors.textPrimary)
            monitor.selectedDeviceAddress?.let {
                Text(it, color = ArtisanTheme.colors.textSecondary, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
            ArtisanAction(
                label = "前往設備監控",
                onClick = onDeviceMonitor,
                modifier = Modifier.fillMaxWidth(),
                emphasis = ArtisanActionEmphasis.SECONDARY,
            )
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
    onSecondCrackStart: () -> Unit,
    onDrop: () -> Unit,
    onCustomEvent: () -> Unit,
    onStop: () -> Unit,
    stopEnabled: Boolean = session.status == RoastSessionStatus.RUNNING,
    stopLabel: String = "停止烘焙",
    notice: String? = null,
) {
    var actionsExpanded by rememberSaveable { mutableStateOf(false) }
    var customEventDialogVisible by rememberSaveable { mutableStateOf(false) }
    var clockNowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    val hasCharge = events.any { it.type.id == RoastEventTypes.CHARGE.id }
    val hasFirstCrack = events.any { it.type.id == RoastEventTypes.FIRST_CRACK_START.id }
    val hasFirstCrackEnd = events.any { it.type.id == RoastEventTypes.FIRST_CRACK_END.id }
    val hasSecondCrack = events.any { it.type.id == RoastEventTypes.SECOND_CRACK_START.id }
    val hasDrop = events.any { it.type.id == RoastEventTypes.DROP.id }
    val nextAction = when {
        !hasCharge -> "投豆" to onCharge
        !hasFirstCrack -> "一爆" to onFirstCrackStart
        !hasDrop -> "出豆" to onDrop
        else -> null
    }
    LaunchedEffect(session.status, session.startTimeMillis, session.endTimeMillis) {
        if (session.status == RoastSessionStatus.RUNNING && session.startTimeMillis != null) {
            while (true) {
                clockNowMillis = System.currentTimeMillis()
                delay(1_000L)
            }
        } else {
            clockNowMillis = session.endTimeMillis ?: System.currentTimeMillis()
        }
    }
    val startTimeMillis = session.startTimeMillis
    val liveDurationMillis = if (
        session.status == RoastSessionStatus.RUNNING && startTimeMillis != null
    ) {
        maxOf(session.elapsedMillis, clockNowMillis - startTimeMillis)
    } else {
        session.elapsedMillis
    }
    val displaySession = session.copy(elapsedMillis = liveDurationMillis)

    Surface(modifier = Modifier.fillMaxSize(), color = ArtisanTheme.colors.background) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(ArtisanTheme.tokens.spacing.screen)
                    .padding(bottom = 176.dp),
                verticalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.section),
            ) {
                ArtisanAction("返回主選單", onBackToHome, emphasis = ArtisanActionEmphasis.SECONDARY)
                notice?.let { ArtisanStatus(it, ArtisanStatusKind.WARNING) }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val spacing = ArtisanTheme.tokens.spacing.section
                    val minimumColumnWidth = 170.dp * LocalDensity.current.fontScale
                    val canFitSideBySide = maxWidth >= minimumColumnWidth * 2 + spacing

                    if (canFitSideBySide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing),
                            verticalAlignment = Alignment.Top,
                        ) {
                            RoastWorkspaceStatus(session, Modifier.weight(1f))
                            RoastTimeMetric(liveDurationMillis, Modifier.weight(1f))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                            RoastWorkspaceStatus(session, Modifier.fillMaxWidth())
                            RoastTimeMetric(liveDurationMillis, Modifier.fillMaxWidth())
                        }
                    }
                }

                PrimaryChannelMetrics(displaySession, chartChannels, rates)

                RoastChart(
                    snapshot = displaySession,
                    channels = chartChannels,
                    modifier = Modifier.fillMaxWidth(),
                    title = "烘焙溫度曲線",
                )

                OtherChannelAndErrorDetails(session, chartChannels)

                ArtisanSection("事件紀錄") { EventList(events) }
            }

            RoastQuickActions(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        horizontal = ArtisanTheme.tokens.spacing.screen,
                        vertical = ArtisanTheme.tokens.spacing.compact,
                    ),
                actionsExpanded = actionsExpanded,
                onToggle = { actionsExpanded = !actionsExpanded },
                showFirstCrackEnd = hasFirstCrack && !hasFirstCrackEnd && !hasDrop,
                showSecondCrack = hasFirstCrackEnd && !hasSecondCrack && !hasDrop,
                nextAction = nextAction?.let { (label, onClick) ->
                    label to {
                        actionsExpanded = false
                        onClick()
                    }
                },
                onFirstCrackEnd = {
                    actionsExpanded = false
                    onFirstCrackEnd()
                },
                onSecondCrackStart = {
                    actionsExpanded = false
                    onSecondCrackStart()
                },
                onCustomEvent = {
                    actionsExpanded = false
                    customEventDialogVisible = true
                },
                stopLabel = stopLabel,
                stopEnabled = stopEnabled,
                onStop = {
                    actionsExpanded = false
                    onStop()
                },
            )
        }
    }

    if (customEventDialogVisible) {
        AlertDialog(
            onDismissRequest = { customEventDialogVisible = false },
            title = { Text("新增事件") },
            text = {
                OutlinedTextField(
                    value = customEventName,
                    onValueChange = onCustomEventNameChanged,
                    label = { Text("事件名稱") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCustomEvent()
                        customEventDialogVisible = false
                    },
                    enabled = customEventName.isNotBlank(),
                ) { Text("加入") }
            },
            dismissButton = {
                TextButton(onClick = { customEventDialogVisible = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun RoastQuickActions(
    modifier: Modifier,
    actionsExpanded: Boolean,
    onToggle: () -> Unit,
    showFirstCrackEnd: Boolean,
    showSecondCrack: Boolean,
    nextAction: Pair<String, () -> Unit>?,
    onFirstCrackEnd: () -> Unit,
    onSecondCrackStart: () -> Unit,
    onCustomEvent: () -> Unit,
    stopLabel: String,
    stopEnabled: Boolean,
    onStop: () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ArtisanTheme.colors.surfaceRaised,
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.compact),
        ) {
            nextAction?.let { (label, onClick) ->
                Button(
                    onClick = onClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArtisanTheme.colors.accent,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) { Text(label) }
            } ?: Spacer(modifier = Modifier.weight(1f))

            Box {
                IconButton(
                    onClick = onToggle,
                    modifier = Modifier.size(48.dp),
                ) {
                    Text("⋮", color = ArtisanTheme.colors.textPrimary)
                }

                DropdownMenu(
                    expanded = actionsExpanded,
                    onDismissRequest = onToggle,
                ) {
                    if (showFirstCrackEnd) {
                        DropdownMenuItem(
                            text = { Text("一爆結束") },
                            onClick = onFirstCrackEnd,
                        )
                    }
                    if (showSecondCrack) {
                        DropdownMenuItem(
                            text = { Text("二爆開始") },
                            onClick = onSecondCrackStart,
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("其他事件") },
                        onClick = onCustomEvent,
                    )
                    if (stopEnabled) {
                        DropdownMenuItem(
                            text = { Text(stopLabel, color = ArtisanTheme.colors.accent) },
                            onClick = onStop,
                        )
                    }
                }
            }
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
        ArtisanSection("烘焙完成") {
            Text(
                "${session.beanName} · ${elapsedLabel(session.snapshot.elapsedMillis)}",
                color = ArtisanTheme.colors.textSecondary,
                style = MaterialTheme.typography.bodyLarge,
            )
            ArtisanStatus("已完成", ArtisanStatusKind.CONNECTED, session.sessionId)
            Text(
                "設定檔：${requireNotNull(session.snapshot.profile).profileId}",
                color = ArtisanTheme.colors.textPrimary,
            )
        }
        PrimaryChannelMetrics(session.snapshot, chartChannels, rates)
        RoastChart(
            snapshot = session.snapshot,
            channels = chartChannels,
            modifier = Modifier.fillMaxWidth(),
            title = "完成曲線",
        )
        ArtisanSection("烘焙事件") { EventList(session.events) }

        if (session.snapshot.status == RoastSessionStatus.STOPPED) {
            ArtisanSection(
                title = ".alog 匯出與分享",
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
        SessionDetailSection(session)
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
        ArtisanSection("烘焙歷史") {
            when {
                loading -> ArtisanStatus("正在載入…", ArtisanStatusKind.INFO)
                errorMessage != null -> ArtisanStatus(errorMessage, ArtisanStatusKind.ERROR)
                sessions.isEmpty() -> ArtisanStatus("目前沒有完成的烘焙紀錄", ArtisanStatusKind.INFO)
                else -> sessions.forEach { session ->
                    ArtisanSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onOpen(session.sessionId) },
                    ) {
                        Text(
                            session.beanName,
                            color = ArtisanTheme.colors.textPrimary,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            "${formatDateTime(requireNotNull(session.snapshot.startTimeMillis))} · ${elapsedLabel(session.snapshot.elapsedMillis)}",
                            color = ArtisanTheme.colors.textSecondary,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            "設定檔：${requireNotNull(session.snapshot.profile).profileId}",
                            color = ArtisanTheme.colors.textSecondary,
                            style = MaterialTheme.typography.bodySmall,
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
        ArtisanSection("歷史詳細資料") {
            Text(
                "${formatDateTime(requireNotNull(session.snapshot.startTimeMillis))} · ${session.beanName}",
                color = ArtisanTheme.colors.textSecondary,
                style = MaterialTheme.typography.bodyLarge,
            )
            ArtisanStatus("已完成", ArtisanStatusKind.CONNECTED, elapsedLabel(session.snapshot.elapsedMillis))
        }
        RoastChart(
            session.snapshot,
            chartChannels,
            modifier = Modifier.fillMaxWidth(),
            title = "歷史溫度曲線",
        )
        PrimaryChannelMetrics(session.snapshot, chartChannels, rates)
        OtherChannelAndErrorDetails(session.snapshot, chartChannels)
        ArtisanSection("烘焙事件") { EventList(session.events) }
        ArtisanSection(
            ".alog 匯出與分享",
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
        SessionDetailSection(session)
    }
}

@Composable
private fun RoastWorkspaceStatus(session: RoastSessionSnapshot, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = "烘焙狀態",
            color = ArtisanTheme.colors.textPrimary,
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.section))
        ArtisanStatus(
            label = session.status.roastLabel(),
            kind = if (session.status == RoastSessionStatus.RUNNING) {
                ArtisanStatusKind.CONNECTED
            } else {
                ArtisanStatusKind.WARNING
            },
        )
        session.beanName?.let { beanName ->
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = beanName,
                color = ArtisanTheme.colors.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 18.dp),
            )
        }
    }
}

@Composable
private fun RoastTimeMetric(elapsedMillis: Long, modifier: Modifier = Modifier) {
    ArtisanMetric(
        label = "經過時間",
        value = elapsedLabel(elapsedMillis),
        modifier = modifier,
    )
}

@Composable
private fun PrimaryChannelMetrics(
    session: RoastSessionSnapshot,
    chartChannels: List<RoastChartChannelDefinition>,
    rates: List<RoastRateOfRiseSeries>,
) {
    ArtisanSection("溫度") {
        val latest = session.latestSample
        if (chartChannels.isEmpty()) {
            ArtisanStatus("尚未設定溫度通道", ArtisanStatusKind.WARNING)
        } else {
            val metrics = chartChannels.take(2).map { channel ->
                val reading = latest?.readings?.firstOrNull { it.channelId == channel.channelId }
                val rate = rates.firstOrNull { it.channelId == channel.channelId }
                MetricCardData(
                    label = channel.label,
                    value = reading?.value?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                    unit = reading?.unit ?: channel.unit,
                    detail = reading?.error,
                    trend = rate?.let(::rateOfRiseLabel),
                    trendColor = when (rate?.latest?.status) {
                        RoastRateOfRiseStatus.WARM_UP -> ArtisanTheme.colors.warning
                        else -> ArtisanTheme.colors.textSecondary
                    },
                )
            }
            AdaptiveMetricCards(metrics)
        }
    }
}

private data class MetricCardData(
    val label: String,
    val value: String,
    val unit: String?,
    val detail: String?,
    val trend: String?,
    val trendColor: Color,
)

@Composable
private fun AdaptiveMetricCards(metrics: List<MetricCardData>) {
    val tokens = ArtisanTheme.tokens
    val fontScale = LocalDensity.current.fontScale
    val minimumMetricCardWidth = 140.dp * fontScale + tokens.spacing.section * 2

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val canFitInTwoColumns = maxWidth >=
            minimumMetricCardWidth * 2 + tokens.spacing.section

        if (canFitInTwoColumns) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.section),
            ) {
                metrics.forEach { metric ->
                    PrimaryMetricCard(metric, Modifier.weight(1f))
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.section)) {
                metrics.forEach { metric ->
                    PrimaryMetricCard(metric, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun PrimaryMetricCard(metric: MetricCardData, modifier: Modifier = Modifier) {
    ArtisanMetric(
        label = metric.label,
        value = metric.value,
        unit = metric.unit,
        detail = metric.detail,
        trend = metric.trend,
        trendColor = metric.trendColor,
        modifier = modifier,
    )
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

    ArtisanSection("其他通道與錯誤") {
        others.forEach { reading ->
            ArtisanDebugValue(
                reading.channelId,
                "${reading.value?.let { String.format(Locale.US, "%.1f", it) } ?: "—"}${reading.unit?.let { " $it" }.orEmpty()} · 原始值 ${reading.rawValue ?: "—"}",
            )
        }
        errors.forEach { reading ->
            ArtisanStatus(reading.channelId, ArtisanStatusKind.ERROR, reading.error)
        }
    }
}

private fun rateOfRiseLabel(series: RoastRateOfRiseSeries): String {
    val latest = series.latest ?: return "RoR 尚無資料"
    return when (latest.status) {
        RoastRateOfRiseStatus.AVAILABLE ->
            "RoR ${String.format(Locale.US, "%.1f", latest.rateCelsiusPerMinute)} °C/min"
        RoastRateOfRiseStatus.WARM_UP -> "RoR 資料不足"
        RoastRateOfRiseStatus.UNAVAILABLE -> "RoR 不可用"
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
                "${elapsedLabel(event.elapsedMillis)} · ${event.displayLabel()}",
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
    var detailsExpanded by rememberSaveable { mutableStateOf(false) }
    ArtisanSection("詳細資料") {
        ArtisanAction(
            label = if (detailsExpanded) "收合技術詳細資料" else "顯示技術詳細資料",
            onClick = { detailsExpanded = !detailsExpanded },
            modifier = Modifier.fillMaxWidth(),
            emphasis = ArtisanActionEmphasis.SECONDARY,
        )
        if (detailsExpanded) {
            ArtisanDebugValue("紀錄 ID", session.sessionId)
            ArtisanDebugValue("豆子", session.beanName)
            ArtisanDebugValue("設備", session.device.name ?: "—")
            ArtisanDebugValue("位址", session.device.address ?: "—")
            ArtisanDebugValue("設定檔", requireNotNull(session.snapshot.profile).profileId)
            ArtisanDebugValue("版本", requireNotNull(session.snapshot.profile).profileVersion)
            ArtisanDebugValue("設定檔 JSON", session.profileSnapshotJson)
            session.channels.sortedBy { it.ordinal }.forEach { channel ->
                ArtisanDebugValue(
                    channel.channelId,
                    "${channel.semanticRole} · ${channel.unit ?: "—"}${if (channel.primary) " · 主要" else ""}",
                )
            }
            ArtisanDebugValue("資料筆數", session.snapshot.samples.size.toString())
            ArtisanDebugValue("事件數", session.events.size.toString())
            session.snapshot.latestSample?.readings?.forEach { reading ->
                ArtisanDebugValue("原始值 ${reading.channelId}", reading.rawValue?.toString() ?: "—")
            }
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
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(ArtisanTheme.tokens.spacing.screen),
            verticalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.section),
        ) {
            content()
        }
    }
}

fun chartDefinitions(session: RoastPersistedSession): List<RoastChartChannelDefinition> {
    val hasSemanticMapping = session.channels.any {
        it.semanticRole == RoastChannelSemanticRole.BT || it.semanticRole == RoastChannelSemanticRole.ET
    }
    val preferred = session.channels.filter {
        it.semanticRole == RoastChannelSemanticRole.BT || it.semanticRole == RoastChannelSemanticRole.ET || it.primary
    }
    val selected = (preferred.ifEmpty { session.channels }).distinctBy { it.channelId }.take(2)
    return selected.mapIndexed { index, channel ->
        val role = if (!hasSemanticMapping && channel.semanticRole == RoastChannelSemanticRole.OTHER) {
            defaultChannelSemanticRole(session.snapshot.profile?.profileId, channel.channelId)
        } else {
            channel.semanticRole
        }
        RoastChartChannelDefinition(
            channelId = channel.channelId,
            label = when (role) {
                RoastChannelSemanticRole.BT -> "豆溫（BT）"
                RoastChannelSemanticRole.ET -> "爐溫（ET）"
                RoastChannelSemanticRole.OTHER -> when (index) {
                    0 -> "溫度 A"
                    1 -> "溫度 B"
                    else -> "其他溫度"
                }
            },
            unit = channel.unit,
        )
    }
}

private fun RoastEvent.displayLabel(): String = when (type.id) {
    RoastEventTypes.DRY_END.id -> "脫水結束"
    else -> type.displayName
}

private fun RoastSessionStatus.homeLabel(): String = when (this) {
    RoastSessionStatus.IDLE -> "目前沒有進行中的烘焙"
    RoastSessionStatus.RUNNING -> "烘焙進行中"
    RoastSessionStatus.STOPPED -> "上一鍋已完成"
}

private fun RoastSessionStatus.roastLabel(): String = when (this) {
    RoastSessionStatus.IDLE -> "尚未開始"
    RoastSessionStatus.RUNNING -> "烘焙進行中"
    RoastSessionStatus.STOPPED -> "已完成"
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
