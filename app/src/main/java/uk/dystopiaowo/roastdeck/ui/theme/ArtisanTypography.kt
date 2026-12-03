package uk.dystopiaowo.roastdeck.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import uk.dystopiaowo.roastdeck.R

/**
 * OpenType tabular numerals feature ("tnum") keeps digits at equal advance width
 * so live-updating roast readings (BT/ET, RoR, timers) do not jitter horizontally.
 */
const val TABULAR_NUMERALS_FEATURE: String = "tnum"

val RoastDeckFontProvider: GoogleFont.Provider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs,
)

val PoppinsGoogleFont: GoogleFont = GoogleFont("Poppins")
val NotoSansTcGoogleFont: GoogleFont = GoogleFont("Noto Sans TC")

/**
 * Latin display, brand, and numeric font family loaded via Google Play Services
 * Downloadable Fonts. Falls back automatically to system sans-serif / CJK glyphs
 * when offline or when a glyph is not covered by Poppins.
 */
val PoppinsFontFamily: FontFamily = FontFamily(
    Font(googleFont = PoppinsGoogleFont, fontProvider = RoastDeckFontProvider, weight = FontWeight.Normal),
    Font(googleFont = PoppinsGoogleFont, fontProvider = RoastDeckFontProvider, weight = FontWeight.Medium),
    Font(googleFont = PoppinsGoogleFont, fontProvider = RoastDeckFontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = PoppinsGoogleFont, fontProvider = RoastDeckFontProvider, weight = FontWeight.Bold),
)

/**
 * Traditional Chinese UI font family (思源黑體 / Noto Sans TC) loaded via
 * Downloadable Fonts so large CJK font binaries do not inflate the APK size.
 */
val NotoSansTcFontFamily: FontFamily = FontFamily(
    Font(googleFont = NotoSansTcGoogleFont, fontProvider = RoastDeckFontProvider, weight = FontWeight.Normal),
    Font(googleFont = NotoSansTcGoogleFont, fontProvider = RoastDeckFontProvider, weight = FontWeight.Medium),
    Font(googleFont = NotoSansTcGoogleFont, fontProvider = RoastDeckFontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = NotoSansTcGoogleFont, fontProvider = RoastDeckFontProvider, weight = FontWeight.Bold),
)

val ArtisanBrandFontFamily: FontFamily = PoppinsFontFamily
val ArtisanUiFontFamily: FontFamily = NotoSansTcFontFamily
val ArtisanNumericFontFamily: FontFamily = PoppinsFontFamily

fun TextStyle.tabularNumerals(): TextStyle = copy(
    fontFeatureSettings = TABULAR_NUMERALS_FEATURE,
)

private val BaseMaterialTypography = Typography()

val ArtisanMaterialTypography: Typography = Typography(
    displayLarge = BaseMaterialTypography.displayLarge.copy(
        fontFamily = ArtisanBrandFontFamily,
    ).tabularNumerals(),
    displayMedium = BaseMaterialTypography.displayMedium.copy(
        fontFamily = ArtisanBrandFontFamily,
    ).tabularNumerals(),
    displaySmall = BaseMaterialTypography.displaySmall.copy(
        fontFamily = ArtisanBrandFontFamily,
    ).tabularNumerals(),
    headlineLarge = BaseMaterialTypography.headlineLarge.copy(
        fontFamily = ArtisanBrandFontFamily,
    ),
    headlineMedium = BaseMaterialTypography.headlineMedium.copy(
        fontFamily = ArtisanBrandFontFamily,
    ),
    headlineSmall = BaseMaterialTypography.headlineSmall.copy(
        fontFamily = ArtisanBrandFontFamily,
    ),
    titleLarge = BaseMaterialTypography.titleLarge.copy(
        fontFamily = ArtisanUiFontFamily,
    ),
    titleMedium = BaseMaterialTypography.titleMedium.copy(
        fontFamily = ArtisanUiFontFamily,
    ),
    titleSmall = BaseMaterialTypography.titleSmall.copy(
        fontFamily = ArtisanUiFontFamily,
    ),
    bodyLarge = BaseMaterialTypography.bodyLarge.copy(
        fontFamily = ArtisanUiFontFamily,
    ),
    bodyMedium = BaseMaterialTypography.bodyMedium.copy(
        fontFamily = ArtisanUiFontFamily,
    ),
    bodySmall = BaseMaterialTypography.bodySmall.copy(
        fontFamily = ArtisanUiFontFamily,
    ),
    labelLarge = BaseMaterialTypography.labelLarge.copy(
        fontFamily = ArtisanUiFontFamily,
    ),
    labelMedium = BaseMaterialTypography.labelMedium.copy(
        fontFamily = ArtisanUiFontFamily,
    ),
    labelSmall = BaseMaterialTypography.labelSmall.copy(
        fontFamily = ArtisanUiFontFamily,
    ),
)

@Immutable
data class FontLicenseNotice(
    val name: String,
    val copyright: String,
    val license: String,
)

val RoastDeckFontLicenses: List<FontLicenseNotice> = listOf(
    FontLicenseNotice(
        name = "Poppins",
        copyright = "Copyright 2020 The Poppins Project Authors (Indian Type Foundry)",
        license = "SIL Open Font License 1.1",
    ),
    FontLicenseNotice(
        name = "Noto Sans TC（思源黑體）",
        copyright = "Copyright 2014-2024 Adobe / Google LLC",
        license = "SIL Open Font License 1.1",
    ),
)
