package app.yougram.core.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.*
import org.junit.Test

class SelectionColorsTest {
    @Test fun allAccentChoicesStayReadableOnSelectedControls() {
        for (scheme in listOf(darkColorScheme(), lightColorScheme())) {
            for (accent in Accents) {
                val theme = scheme.copy(primary = accent.color)
                val ink = theme.selectionInk
                assertTrue(accent.name, contrast(ink, theme.selectionFill) >= MIN_TEXT_CONTRAST)
                assertNotEquals(accent.name, Color.Black, ink)
                assertNotEquals(accent.name, Color.White, ink)
            }
        }
    }

    @Test fun darkModeKeepsBlueTextOnTheTintedSurface() {
        val theme = darkColorScheme(primary = Color(0xff65b4f0), onPrimary = Color.Black)
        assertEquals(theme.primary, theme.selectionInk)
        assertNotEquals(theme.primary, theme.selectionFill)
    }
}
