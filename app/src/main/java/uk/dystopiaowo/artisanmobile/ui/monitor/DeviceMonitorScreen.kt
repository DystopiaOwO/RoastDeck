package uk.dystopiaowo.artisanmobile.ui.monitor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import uk.dystopiaowo.artisanmobile.domain.BluetoothDeviceInfo
import uk.dystopiaowo.artisanmobile.roast.RoastChannelSemanticRole
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanAction
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanActionEmphasis
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanDebugValue
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanDeviceRow
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanMetric
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanSection
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanStatus
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanStatusKind
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanSurface
import uk.dystopiaowo.artisanmobile.ui.theme.ArtisanTheme

data class DeviceChannelMappingUiState(
    val channelId: String,
    val label: String,
    val role: RoastChannelSemanticRole,
)

/** Device-only surface: no roast start/stop, chart, events, export or share. */
@Composable
fun DeviceMonitorScreen(
    state: MonitorUiState,
    debug: MonitorDebugUiState,
    mappings: List<DeviceChannelMappingUiState>,
    onBack: () -> Unit,
    onConnect: (BluetoothDeviceInfo) -> Unit,
    onDisconnect: (BluetoothDeviceInfo) -> Unit,
    onReconnect: (BluetoothDeviceInfo) -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onRefreshDevices: () -> Unit,
    onProfileManagement: () -> Unit,
    onRoleSelected: (String, RoastChannelSemanticRole) -> Unit,
    onDebugToggle: () -> Unit,
) {
    val colors = ArtisanTheme.colors
    val selectedDevice = state.pairedDevices.firstOrNull { it.address == state.selectedDeviceAddress }
    val connectionKind = when (state.connectionState) {
        MonitorConnectionUiState.CONNECTED -> ArtisanStatusKind.CONNECTED
        MonitorConnectionUiState.ERROR -> ArtisanStatusKind.ERROR
        MonitorConnectionUiState.CONNECTING -> ArtisanStatusKind.WARNING
        MonitorConnectionUiState.DISCONNECTED -> ArtisanStatusKind.DISCONNECTED
    }
    val connectionLabel = when (state.connectionState) {
        MonitorConnectionUiState.CONNECTED -> "已連線"
        MonitorConnectionUiState.CONNECTING -> "連線中"
        MonitorConnectionUiState.ERROR -> "連線錯誤"
        MonitorConnectionUiState.DISCONNECTED -> "未連線"
    }

    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(ArtisanTheme.tokens.spacing.screen),
            verticalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.section),
        ) {
            ArtisanAction("返回主選單", onBack, emphasis = ArtisanActionEmphasis.SECONDARY)

            ArtisanSection(
                title = "設備監控",
            ) {
                ArtisanStatus(connectionLabel, connectionKind, state.selectedDeviceName ?: "尚未選擇裝置")
                state.connectionDetail?.let {
                    Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                    Text(it, color = colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                Text(
                    "設定檔：${state.profileName} · 最後更新：${state.lastUpdate}",
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                ArtisanAction(
                    "設定檔與顯示設定",
                    onProfileManagement,
                    emphasis = ArtisanActionEmphasis.SECONDARY,
                )
            }

            ArtisanSection("裝置") {
                if (state.permissionMessage.isNotBlank()) {
                    ArtisanStatus(state.permissionMessage, ArtisanStatusKind.WARNING)
                    Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                }
                if (state.canRequestBluetoothPermission) {
                    ArtisanAction(
                        "授予 Bluetooth 權限",
                        onRequestBluetoothPermission,
                        modifier = Modifier.fillMaxWidth(),
                        emphasis = ArtisanActionEmphasis.SECONDARY,
                    )
                    Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                }
                if (state.pairedDevices.isEmpty()) {
                    ArtisanStatus("目前沒有可用的已配對設備", ArtisanStatusKind.INFO)
                } else {
                    state.pairedDevices.forEach { device ->
                        ArtisanDeviceRow(
                            name = device.name,
                            address = device.address,
                            status = if (device.address == state.selectedDeviceAddress) "目前選取" else "可選擇",
                            onConnect = { onConnect(device) },
                            onDisconnect = { onDisconnect(device) },
                            onReconnect = { onReconnect(device) },
                            connectLabel = "連線",
                            disconnectLabel = "中斷",
                            reconnectLabel = "重新連線",
                        )
                        Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.section))
                    }
                }
                ArtisanAction(
                    "重新整理裝置",
                    onRefreshDevices,
                    modifier = Modifier.fillMaxWidth(),
                    emphasis = ArtisanActionEmphasis.SECONDARY,
                )
            }

            ArtisanSection("連線操作") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.compact),
                ) {
                    ArtisanAction(
                        "連線",
                        { selectedDevice?.let(onConnect) },
                        modifier = Modifier.weight(1f),
                        enabled = selectedDevice != null && state.connectionState != MonitorConnectionUiState.CONNECTING,
                    )
                    ArtisanAction(
                        "中斷",
                        { selectedDevice?.let(onDisconnect) },
                        modifier = Modifier.weight(1f),
                        emphasis = ArtisanActionEmphasis.SECONDARY,
                        enabled = selectedDevice != null && state.connectionState != MonitorConnectionUiState.DISCONNECTED,
                    )
                    ArtisanAction(
                        "重新連線",
                        { selectedDevice?.let(onReconnect) },
                        modifier = Modifier.weight(1f),
                        emphasis = ArtisanActionEmphasis.SECONDARY,
                        enabled = selectedDevice != null,
                    )
                }
            }

            if (state.notice.isNotBlank()) {
                ArtisanStatus(state.notice, ArtisanStatusKind.INFO)
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val spacing = ArtisanTheme.tokens.spacing.section
                val minimumCardWidth = 140.dp * LocalDensity.current.fontScale + spacing * 2
                if (maxWidth >= minimumCardWidth * 2 + spacing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing),
                    ) {
                        state.channels.take(2).forEach { channel ->
                            DeviceMetricCard(channel, Modifier.weight(1f))
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                        state.channels.take(2).forEach { channel ->
                            DeviceMetricCard(channel, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
            state.channels.drop(2).forEach { channel ->
                DeviceMetricCard(channel, Modifier.fillMaxWidth())
            }
            state.channels.filter { it.error != null }.forEach { channel ->
                ArtisanStatus("${channel.label} 讀取錯誤", ArtisanStatusKind.ERROR, channel.error)
            }

            ArtisanSection(
                title = "通道對應",
            ) {
                mappings.forEach { mapping ->
                    ArtisanSurface(modifier = Modifier.fillMaxWidth()) {
                        Text(mapping.label, color = colors.textPrimary, style = MaterialTheme.typography.titleMedium)
                        Text(mapping.channelId, color = colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.compact),
                        ) {
                            RoastChannelSemanticRole.entries.forEach { role ->
                                ArtisanAction(
                                    label = role.displayName(),
                                    onClick = { onRoleSelected(mapping.channelId, role) },
                                    emphasis = if (mapping.role == role) {
                                        ArtisanActionEmphasis.PRIMARY
                                    } else {
                                        ArtisanActionEmphasis.SECONDARY
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                }
            }

            ArtisanSection("診斷資訊") {
                ArtisanAction(
                    if (state.debugExpanded) "收合診斷資訊" else "顯示診斷資訊",
                    onDebugToggle,
                    emphasis = ArtisanActionEmphasis.SECONDARY,
                )
                if (state.debugExpanded) {
                    Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.compact))
                    ArtisanSurface {
                        ArtisanDebugValue("MAC", debug.mac)
                        ArtisanDebugValue("最後 TX HEX", debug.lastTxHex)
                        ArtisanDebugValue("最後 RX HEX", debug.lastRxHex)
                        ArtisanDebugValue("回應時間", debug.responseTime)
                        ArtisanDebugValue("CRC", debug.crc)
                        ArtisanDebugValue("錯誤", debug.lastError)
                    }
                }
            }
        }
    }
}

private fun RoastChannelSemanticRole.displayName(): String = when (this) {
    RoastChannelSemanticRole.ET -> "爐溫（ET）"
    RoastChannelSemanticRole.BT -> "豆溫（BT）"
    RoastChannelSemanticRole.OTHER -> "其他"
}

@Composable
private fun DeviceMetricCard(channel: MonitorChannelUiState, modifier: Modifier = Modifier) {
    ArtisanMetric(
        label = channel.label,
        value = channel.value,
        unit = channel.unit,
        detail = "原始值：${channel.rawValue}",
        modifier = modifier,
    )
}
