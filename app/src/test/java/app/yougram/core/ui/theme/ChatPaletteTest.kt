package app.yougram.core.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import app.yougram.core.settings.ChatPrefs
import app.yougram.core.ui.wallpaper.DoodleDesign
import app.yougram.core.ui.wallpaper.WallpaperConfig
import app.yougram.core.ui.wallpaper.WallpaperKind
import org.junit.Assert.*
import org.junit.Test

class ChatPaletteTest {
    @Test fun lightOutgoingUsesSeparateTimeToneAndDarkUsesBrightBubbles() {
        val day = lightColorScheme().messageColors(true, ChatPrefs())
        val night = darkColorScheme().messageColors(true, ChatPrefs())
        assertEquals(.78f, day.background.luminance(), .005f)
        assertEquals(.17f, day.metadata.luminance(), .005f)
        assertTrue(night.background.luminance() > night.text.luminance())
        assertEquals(Color.White, lightColorScheme().messageColors(false, ChatPrefs()).background)
    }

    private val flowDesign = WallpaperConfig(kind = WallpaperKind.Doodles)

    @Test fun palettesHaveReadableButtonsAndMessagesInBothModes() {
        for (base in listOf(lightColorScheme(), darkColorScheme())) {
            for (palette in DoodleDesign.entries) {
                val scheme = base.forWallpaper(flowDesign.copy(doodleDesign = palette))
                for (mine in listOf(false, true)) {
                    val colors = scheme.messageColors(mine, ChatPrefs())
                    assertTrue(palette.name, contrast(colors.text, colors.background) >= MIN_TEXT_CONTRAST)
                }
                assertTrue(contrast(scheme.primary, scheme.onPrimary) >= MIN_TEXT_CONTRAST)
                assertTrue(contrast(scheme.tertiaryContainer, scheme.onTertiaryContainer) >= MIN_TEXT_CONTRAST)
            }
        }
    }

    @Test fun flowIsTealAndOrbitIsBlueWithTheSameBaseTheme() {
        for (base in listOf(lightColorScheme(), darkColorScheme())) {
            val green = base.forWallpaper(flowDesign)
            val blue = base.forWallpaper(flowDesign.copy(doodleDesign = DoodleDesign.Orbit))
            for (color in listOf(green.primaryContainer, green.primary, green.tertiaryContainer)) {
                assertTrue(color.green > color.blue && color.green > color.red)
            }
            assertTrue(blue.primaryContainer.blue > blue.primaryContainer.green)
        }
    }

    @Test fun customColorsOverrideWallpaperIndependently() {
        val scheme = darkColorScheme().forWallpaper(flowDesign)
        val prefs = ChatPrefs(ownBubbleColor = 0xFFFFDDDD, bubbleOpacity = 75)
        val outgoing = scheme.messageColors(true, prefs)
        assertEquals(Color(0xFFFFDDDD).copy(alpha = 0.75f), outgoing.background)
        assertEquals(Color.Black, outgoing.text)
        assertEquals(scheme.surfaceContainerHigh.copy(alpha = 0.75f), scheme.messageColors(false, prefs).background)
    }

    @Test fun lightDoodlesUseLightHeaderAndInputEvenInDarkMode() {
        for (design in listOf(DoodleDesign.Shapes, DoodleDesign.Sketch)) {
            val scheme = darkColorScheme().forWallpaper(flowDesign.copy(doodleDesign = design))
            assertTrue(scheme.surfaceContainer.luminance() > 0.5f)
            assertTrue(scheme.surfaceContainerLowest.luminance() > 0.5f)
            assertTrue(contrast(scheme.onSurface, scheme.surfaceContainer) >= MIN_TEXT_CONTRAST)
        }
    }

    @Test fun otherWallpapersStillUseTheAppTheme() {
        val scheme = darkColorScheme()
        for (kind in WallpaperKind.entries.filterNot { it == WallpaperKind.Doodles }) {
            assertSame(scheme, scheme.forWallpaper(flowDesign.copy(kind = kind)))
        }
    }
}
