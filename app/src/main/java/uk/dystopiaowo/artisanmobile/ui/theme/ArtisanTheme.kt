package uk.dystopiaowo.artisanmobile.ui.theme

import android.app.Activity
import android.view.View
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView

@Immutable
data class ArtisanColors(
    val background: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val accent: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val info: Color,
)

private val LightArtisanColors = ArtisanColors(
    background = Color(0xFFFAF8F5),
    surface = Color(0xFFFFFDFC),
    surfaceRaised = Color(0xFFF4EEE7),
    textPrimary = Color(0xFF2B211B),
    textSecondary = Color(0xFF6B5B51),
    border = Color(0xFFD9CEC4),
    accent = Color(0xFF8B4513),
    success = Color(0xFF226B45),
    warning = Color(0xFF8A5800),
    danger = Color(0xFFA33131),
    info = Color(0xFF245E83),
)

private val DarkArtisanColors = ArtisanColors(
    background = Color(0xFF171310),
    surface = Color(0xFF201B17),
    surfaceRaised = Color(0xFF2B231E),
    textPrimary = Color(0xFFF6EEE8),
    textSecondary = Color(0xFFD0C0B5),
    border = Color(0xFF5D4B40),
    accent = Color(0xFFD58A55),
    success = Color(0xFF71D5A0),
    warning = Color(0xFFE8B74F),
    danger = Color(0xFFF28B82),
    info = Color(0xFF8EC7EF),
)

private val LightMaterialColors = lightColorScheme(
    primary = LightArtisanColors.accent,
    onPrimary = Color.White,
    background = LightArtisanColors.background,
    onBackground = LightArtisanColors.textPrimary,
    surface = LightArtisanColors.surface,
    onSurface = LightArtisanColors.textPrimary,
    surfaceVariant = LightArtisanColors.surfaceRaised,
    onSurfaceVariant = LightArtisanColors.textSecondary,
    outline = LightArtisanColors.border,
    error = LightArtisanColors.danger,
    onError = Color.White,
)

private val DarkMaterialColors = darkColorScheme(
    primary = DarkArtisanColors.accent,
    onPrimary = Color(0xFF32170A),
    background = DarkArtisanColors.background,
    onBackground = DarkArtisanColors.textPrimary,
    surface = DarkArtisanColors.surface,
    onSurface = DarkArtisanColors.textPrimary,
    surfaceVariant = DarkArtisanColors.surfaceRaised,
    onSurfaceVariant = DarkArtisanColors.textSecondary,
    outline = DarkArtisanColors.border,
    error = DarkArtisanColors.danger,
    onError = Color(0xFF3B0808),
)

val LocalArtisanColors = staticCompositionLocalOf { LightArtisanColors }

object ArtisanTheme {
    val colors: ArtisanColors
        @Composable
        @ReadOnlyComposable
        get() = LocalArtisanColors.current

    val tokens: ArtisanDesignTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalArtisanTokens.current
}

@Composable
fun ArtisanTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val useDarkColors = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colors = if (useDarkColors) DarkArtisanColors else LightArtisanColors
    val tokens = ArtisanDesignTokens()
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colors.background.toArgb()
            window.navigationBarColor = colors.background.toArgb()
            window.decorView.systemUiVisibility = if (useDarkColors) {
                0
            } else {
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            }
        }
    }
    MaterialTheme(
        colorScheme = if (useDarkColors) DarkMaterialColors else LightMaterialColors,
        content = {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalArtisanColors provides colors,
                LocalArtisanTokens provides tokens,
                content = content,
            )
        },
    )
}
