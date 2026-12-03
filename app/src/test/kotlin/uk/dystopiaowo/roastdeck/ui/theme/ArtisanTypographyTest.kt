package uk.dystopiaowo.roastdeck.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.googlefonts.GoogleFont
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import uk.dystopiaowo.roastdeck.R

class ArtisanTypographyTest {
    @Test
    fun googleFontDefinitionsTargetPoppinsAndNotoSansTc() {
        assertEquals("Poppins", PoppinsGoogleFont.name)
        assertEquals("Noto Sans TC", NotoSansTcGoogleFont.name)
        val expectedProvider = GoogleFont.Provider(
            providerAuthority = "com.google.android.gms.fonts",
            providerPackage = "com.google.android.gms",
            certificates = R.array.com_google_android_gms_fonts_certs,
        )
        assertEquals(expectedProvider, RoastDeckFontProvider)
    }

    @Test
    fun materialTypographyUsesPoppinsForDisplayAndHeadlinesAndNotoSansTcForUiText() {
        assertEquals(ArtisanBrandFontFamily, ArtisanMaterialTypography.displayLarge.fontFamily)
        assertEquals(ArtisanBrandFontFamily, ArtisanMaterialTypography.displayMedium.fontFamily)
        assertEquals(ArtisanBrandFontFamily, ArtisanMaterialTypography.displaySmall.fontFamily)
        assertEquals(ArtisanBrandFontFamily, ArtisanMaterialTypography.headlineLarge.fontFamily)
        assertEquals(ArtisanBrandFontFamily, ArtisanMaterialTypography.headlineMedium.fontFamily)
        assertEquals(ArtisanBrandFontFamily, ArtisanMaterialTypography.headlineSmall.fontFamily)

        assertEquals(ArtisanUiFontFamily, ArtisanMaterialTypography.titleLarge.fontFamily)
        assertEquals(ArtisanUiFontFamily, ArtisanMaterialTypography.titleMedium.fontFamily)
        assertEquals(ArtisanUiFontFamily, ArtisanMaterialTypography.titleSmall.fontFamily)
        assertEquals(ArtisanUiFontFamily, ArtisanMaterialTypography.bodyLarge.fontFamily)
        assertEquals(ArtisanUiFontFamily, ArtisanMaterialTypography.bodyMedium.fontFamily)
        assertEquals(ArtisanUiFontFamily, ArtisanMaterialTypography.bodySmall.fontFamily)
        assertEquals(ArtisanUiFontFamily, ArtisanMaterialTypography.labelLarge.fontFamily)
        assertEquals(ArtisanUiFontFamily, ArtisanMaterialTypography.labelMedium.fontFamily)
        assertEquals(ArtisanUiFontFamily, ArtisanMaterialTypography.labelSmall.fontFamily)
    }

    @Test
    fun tabularNumeralsHelperAppliesTnumFeature() {
        assertEquals("tnum", TABULAR_NUMERALS_FEATURE)
        assertEquals("tnum", ArtisanTypography().tabularFeatureSettings)
        assertEquals("tnum", TextStyle.Default.tabularNumerals().fontFeatureSettings)
        assertEquals("tnum", ArtisanMaterialTypography.displayLarge.fontFeatureSettings)
        assertEquals("tnum", ArtisanMaterialTypography.displayMedium.fontFeatureSettings)
        assertEquals("tnum", ArtisanMaterialTypography.displaySmall.fontFeatureSettings)
    }

    @Test
    fun fontLicenseNoticesIncludePoppinsAndNotoSansTcUnderSilOfl() {
        assertEquals(2, RoastDeckFontLicenses.size)
        assertTrue(RoastDeckFontLicenses.any { it.name.contains("Poppins") && it.license.contains("SIL Open Font License 1.1") })
        assertTrue(RoastDeckFontLicenses.any { it.name.contains("Noto Sans TC") && it.license.contains("SIL Open Font License 1.1") })
    }

    @Test
    fun downloadableFontCertsAndNoticeFileArePresent() {
        val fontCerts = locateRepoFile(
            "src/main/res/values/font_certs.xml",
            "app/src/main/res/values/font_certs.xml",
        ).readText()
        assertTrue(fontCerts.contains("com_google_android_gms_fonts_certs"))
        assertTrue(fontCerts.contains("com_google_android_gms_fonts_certs_dev"))
        assertTrue(fontCerts.contains("com_google_android_gms_fonts_certs_prod"))

        val notice = locateRepoFile("../NOTICE", "NOTICE").readText()
        assertTrue(notice.contains("Poppins"))
        assertTrue(notice.contains("Noto Sans TC"))
        assertTrue(notice.contains("SIL OPEN FONT LICENSE Version 1.1"))
    }

    @Test
    fun liveRoastNumericSurfacesEnableTabularNumerals() {
        val checkedFiles = listOf(
            "ui/components/ArtisanComponents.kt",
            "ui/app/ArtisanAppScreens.kt",
            "ui/monitor/DeviceMonitorScreen.kt",
            "ui/roast/RoastChart.kt",
        )
        checkedFiles.forEach { relative ->
            val content = locateRepoFile(
                "src/main/java/uk/dystopiaowo/roastdeck/$relative",
                "app/src/main/java/uk/dystopiaowo/roastdeck/$relative",
            ).readText()
            assertTrue(
                "$relative must apply tabularNumerals() to live numeric readouts",
                content.contains(".tabularNumerals()"),
            )
        }
    }

    private fun locateRepoFile(vararg candidates: String): File =
        candidates.map(::File).firstOrNull(File::isFile)
            ?: error("Could not locate any of: ${candidates.joinToString()}")
}
