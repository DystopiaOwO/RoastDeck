package uk.dystopiaowo.artisanmobile.ui.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import uk.dystopiaowo.artisanmobile.ui.theme.ArtisanTheme
import uk.dystopiaowo.artisanmobile.ui.theme.ThemeMode
import uk.dystopiaowo.artisanmobile.ui.theme.ThemeModeController
import uk.dystopiaowo.artisanmobile.ui.theme.SharedPreferencesThemeModeStore

class ThemeDemoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val themeController = ThemeModeController(SharedPreferencesThemeModeStore(this))
        setContent {
            var selectedMode by remember { mutableStateOf(themeController.currentMode()) }
            ArtisanTheme(mode = selectedMode) {
                ThemeDemoScreen(
                    mode = selectedMode,
                    onModeSelected = { mode ->
                        themeController.setMode(mode)
                        selectedMode = mode
                    },
                )
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun ThemeDemoScreen(
    mode: ThemeMode,
    onModeSelected: (ThemeMode) -> Unit,
) {
    val colors = ArtisanTheme.colors
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
        ) {
            Text(
                text = "ArtisanTheme demo",
                color = colors.textPrimary,
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "目前模式：${mode.displayName()}",
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.entries.forEach { candidate ->
                    if (candidate == mode) {
                        Button(onClick = { onModeSelected(candidate) }) {
                            Text(candidate.displayName())
                        }
                    } else {
                        OutlinedButton(onClick = { onModeSelected(candidate) }) {
                            Text(candidate.displayName())
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.surfaceRaised,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.border),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Semantic token preview",
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Accent / 操作", color = colors.accent)
                    Text("Success / 已連線", color = colors.success)
                    Text("Warning / 等待", color = colors.warning)
                    Text("Danger / 錯誤", color = colors.danger)
                    Text("Info / 說明", color = colors.info)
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
