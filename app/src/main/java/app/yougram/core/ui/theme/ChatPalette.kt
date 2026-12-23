package app.yougram.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import app.yougram.YougramApp
import app.yougram.core.settings.ChatPrefs
import app.yougram.core.ui.wallpaper.DoodleDesign
import app.yougram.core.ui.wallpaper.WallpaperConfig
import app.yougram.core.ui.wallpaper.WallpaperKind
import app.yougram.core.ui.wallpaper.WallpaperStore
import app.yougram.core.ui.wallpaper.resolvePreset

internal data class MessageColors(
    val background: Color,
    val text: Color,
    val metadata: Color = Color.Unspecified,
)

private data class Bubbles(val incoming: MessageColors, val outgoing: MessageColors)
private val LocalBubbles = compositionLocalOf<Bubbles?> { null }

@Composable
internal fun messageColors(mine: Boolean): MessageColors {
    val bubbles = LocalBubbles.current
    if (bubbles != null) return if (mine) bubbles.outgoing else bubbles.incoming
    return MaterialTheme.colorScheme.messageColors(mine, ChatPrefs())
}

private fun Color.contrastingText() =
    if (contrast(Color.Black, this) > contrast(Color.White, this)) Color.Black else Color.White

// SlimChat You builds its tones from the accent hue, keeping saturation on neutral themes.
internal class BubbleTones(private val seed: Color) {
    private val high = maxOf(seed.red, seed.green, seed.blue)
    private val low = minOf(seed.red, seed.green, seed.blue)
    private val chroma = high - low
    private val saturation = if (chroma == 0f) 0f else
        (chroma / (1f - kotlin.math.abs(high + low - 1f))).coerceIn(0f, 1f)

    fun tone(floor: Float, lightness: Float): Color {
        val sat = if (saturation < .15f) saturation else maxOf(saturation, floor)
        val range = (1f - kotlin.math.abs(2f * lightness - 1f)) * sat
        val base = lightness - range / 2f
        fun component(value: Float) = if (chroma == 0f) base else
            (base + range * (value - low) / chroma).coerceIn(0f, 1f)
        return Color(component(seed.red), component(seed.green), component(seed.blue))
    }

    fun atLuminance(floor: Float, target: Float): Color {
        var low = 0f
        var high = 1f
        repeat(18) {
            val middle = (low + high) / 2f
            if (tone(floor, middle).luminance() < target) low = middle else high = middle
        }
        return tone(floor, (low + high) / 2f)
    }
}

internal fun ColorScheme.messageColors(mine: Boolean, prefs: ChatPrefs): MessageColors {
    val custom = if (mine) prefs.ownBubbleColor else prefs.otherBubbleColor
    val dark = surface.luminance() < .5f
    val alpha = prefs.bubbleOpacity.coerceIn(20, 100) / 100f
    if (custom != 0L) {
        val bg = Color(custom)
        return MessageColors(bg.copy(alpha = alpha), bg.contrastingText())
    }
    if (!mine) {
        val ink = if (onSurface.luminance() > .5f) androidx.compose.ui.graphics.lerp(onSurface, Color.White, .55f)
            else androidx.compose.ui.graphics.lerp(onSurface, Color.Black, .25f)
        return MessageColors((if (dark) surfaceContainerHigh else Color.White).copy(alpha = alpha), ink)
    }
    val tones = BubbleTones(primary)
    return if (dark) MessageColors(tones.tone(.55f, .76f).copy(alpha = alpha), tones.tone(.50f, .13f))
    else MessageColors(tones.atLuminance(.60f, .78f).copy(alpha = alpha), tones.tone(.45f, .14f),
        tones.atLuminance(.50f, .17f))
}

internal fun ColorScheme.forWallpaper(config: WallpaperConfig): ColorScheme {
    val lightPaper = when (config.kind) {
        WallpaperKind.Doodles -> config.doodleDesign.base.luminance() > 0.5f
        WallpaperKind.Preset, WallpaperKind.Pattern -> config.resolvePreset().colors.map { it.luminance() }.average() > 0.5
        else -> false
    }
    val base = if (lightPaper && surface.luminance() < .5f) {
        androidx.compose.material3.lightColorScheme()
    } else this
    if (config.chatAccent != 0) {
        val tone = BubbleTones(Color(config.chatAccent))
        val dark = base.surface.luminance() < .5f
        val primary = tone.tone(.48f, if (dark) .76f else .34f)
        val bubble = tone.tone(.42f, if (dark) .26f else .89f)
        return base.copy(primary = primary, onPrimary = primary.contrastingText(),
            primaryContainer = bubble, onPrimaryContainer = bubble.contrastingText())
    }
    if (config.kind != WallpaperKind.Doodles) return base
    val dark = base.surface.luminance() < 0.5f
    fun tone(night: Long, day: Long) = Color(if (dark) night else day)
    val (accent, outgoing, incoming) = when (config.doodleDesign) {
        DoodleDesign.Flow -> Triple(tone(0xFF74EDDA, 0xFF006453), tone(0xFF126056, 0xFFBAF7E5), tone(0xFF142E30, 0xFFFFFFFF))
        DoodleDesign.Orbit -> Triple(tone(0xFF8ACFFF, 0xFF135B91), tone(0xFF195581, 0xFFD1EBFF), tone(0xFF202C3A, 0xFFF9FCFF))
        DoodleDesign.Shapes -> Triple(tone(0xFFD9B9FF, 0xFF694098), tone(0xFF573783, 0xFFEBD8FF), tone(0xFF30283C, 0xFFFFFBFF))
        DoodleDesign.Sketch -> Triple(tone(0xFFFFC5A3, 0xFF88411E), tone(0xFF753C2A, 0xFFFFE2C8), tone(0xFF392721, 0xFFFFFCF8))
    }
    return base.copy(
        primary = accent, onPrimary = accent.contrastingText(),
        primaryContainer = outgoing, onPrimaryContainer = outgoing.contrastingText(),
        secondary = accent, onSecondary = accent.contrastingText(),
        secondaryContainer = outgoing, onSecondaryContainer = outgoing.contrastingText(),
        tertiary = accent, onTertiary = accent.contrastingText(),
        tertiaryContainer = outgoing, onTertiaryContainer = outgoing.contrastingText(),
        surfaceContainerHigh = incoming,
    )
}

@Composable
internal fun ChatPalette(
    config: WallpaperConfig = (app.yougram.core.ui.wallpaper.LocalWallpaperStore.current ?: WallpaperStore.get(LocalContext.current)).config.collectAsState().value,
    prefs: ChatPrefs = (LocalContext.current.applicationContext as? YougramApp)
        ?.container?.settings?.chatPrefs?.collectAsState()?.value ?: ChatPrefs(),
    content: @Composable () -> Unit,
) {
    val base = MaterialTheme.colorScheme
    val scheme = remember(base, config) { base.forWallpaper(config) }
    val bubbles = remember(scheme, prefs) {
        Bubbles(scheme.messageColors(false, prefs), scheme.messageColors(true, prefs))
    }
    CompositionLocalProvider(LocalBubbles provides bubbles) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
