package uk.dystopiaowo.artisanmobile.ui.profile

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanAction
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanActionEmphasis
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanProfileRow
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanSection
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanStatus
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanStatusKind
import uk.dystopiaowo.artisanmobile.ui.theme.ArtisanTheme
import uk.dystopiaowo.artisanmobile.ui.theme.ThemeMode

data class ProfileOptionUiState(
    val displayName: String,
    val id: String,
    val active: Boolean,
)

data class ProfileFailureUiState(
    val source: String,
    val error: String,
)

data class ProfileUiState(
    val activeProfileName: String,
    val activeProfileId: String,
    val dryEndTemperatureC: String = "",
    val profiles: List<ProfileOptionUiState> = emptyList(),
    val failures: List<ProfileFailureUiState> = emptyList(),
    val importing: Boolean = false,
    val notice: String? = null,
    val noticeKind: ArtisanStatusKind = ArtisanStatusKind.INFO,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onBackToMonitor: () -> Unit,
    onImportProfile: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onDryEndTemperatureChanged: (String) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    backLabel: String = "返回監控",
) {
    val colors = ArtisanTheme.colors
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(ArtisanTheme.tokens.spacing.screen),
            verticalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.section),
        ) {
            ArtisanAction(
                label = backLabel,
                onClick = onBackToMonitor,
                emphasis = ArtisanActionEmphasis.SECONDARY,
            )

            ArtisanSection(title = "設備設定檔") {
                Text(
                    "目前啟用",
                    color = ArtisanTheme.colors.textSecondary,
                    style = MaterialTheme.typography.labelLarge,
                )
                ArtisanStatus(
                    label = "目前啟用的設定檔：${state.activeProfileName}",
                    kind = ArtisanStatusKind.CONNECTED,
                    detail = state.activeProfileId,
                )
                Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.section))
                Text(
                    "可用設定檔",
                    color = ArtisanTheme.colors.textSecondary,
                    style = MaterialTheme.typography.labelLarge,
                )
                state.profiles.forEachIndexed { index, profile ->
                    ArtisanProfileRow(
                        displayName = profile.displayName,
                        id = profile.id,
                        active = profile.active,
                        onSelect = if (profile.active || state.importing) {
                            null
                        } else {
                            { onSelectProfile(profile.id) }
                        },
                        activeLabel = "目前使用中",
                        selectableLabel = "切換",
                    )
                    if (index < state.profiles.lastIndex) {
                        Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.section))
                    }
                }
                Spacer(modifier = Modifier.height(ArtisanTheme.tokens.spacing.section))
                Text(
                    "匯入設定檔",
                    color = ArtisanTheme.colors.textSecondary,
                    style = MaterialTheme.typography.labelLarge,
                )
                ArtisanAction(
                    label = if (state.importing) "驗證與匯入中…" else "從本機檔案匯入",
                    onClick = onImportProfile,
                    enabled = !state.importing,
                )
            }

            ArtisanSection(
                title = "烘焙設定",
            ) {
                OutlinedTextField(
                    value = state.dryEndTemperatureC,
                    onValueChange = onDryEndTemperatureChanged,
                    label = { androidx.compose.material3.Text("脫水結束溫度（°C，可選）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            state.notice?.let {
                ArtisanStatus(
                    label = it,
                    kind = state.noticeKind,
                )
            }

            if (state.failures.isNotEmpty()) {
                ArtisanSection(
                    title = "載入問題",
                ) {
                    state.failures.forEach { failure ->
                        ArtisanStatus(
                            label = failure.source,
                            kind = ArtisanStatusKind.WARNING,
                            detail = failure.error,
                        )
                    }
                }
            }

            ArtisanSection(
                title = "外觀",
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ArtisanTheme.tokens.spacing.compact),
                ) {
                    ThemeMode.entries.forEach { candidate ->
                        ArtisanAction(
                            label = candidate.displayName(),
                            onClick = { onThemeModeSelected(candidate) },
                            emphasis = if (candidate == state.themeMode) {
                                ArtisanActionEmphasis.PRIMARY
                            } else {
                                ArtisanActionEmphasis.SECONDARY
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

private fun ThemeMode.displayName(): String = when (this) {
    ThemeMode.SYSTEM -> "跟隨系統"
    ThemeMode.LIGHT -> "淺色"
    ThemeMode.DARK -> "深色"
}
