package app.yougram.core.ui.component

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import app.yougram.core.ui.theme.ArtegraSoftFamily
import kotlin.math.roundToInt

// У Artegra Soft высота прописных 1434/2048 em. Для поля ввода берём постоянный
// ориентир, чтобы курсор не скакал при вводе букв с выносными элементами.
private const val CapCenter = 1434f / 4096f

internal fun labelOffsetPx(height: Int, first: Int, last: Int, em: Float, center: Float = em * CapCenter): Int {
    if (first != last || first !in 0..height || em <= 0f) return 0
    return (height / 2f + center - first).coerceIn(-em * 0.12f, em * 0.12f).roundToInt()
}

// Переиспользуем инструменты измерения, не сохраняя текст в общем кэше.
private class LabelMetrics {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bounds = Rect()

    fun center(text: String, face: Typeface, px: Float): Float {
        paint.typeface = face
        paint.textSize = px
        paint.getTextBounds(text, 0, text.length, bounds)
        return if (bounds.isEmpty) px * CapCenter else -bounds.exactCenterY()
    }
}

private val metrics = ThreadLocal.withInitial { LabelMetrics() }

/** Не изменяет размеры, переносы, горизонтальное выравнивание и область нажатия. */
@Composable
internal fun Modifier.alignLabel(
    style: TextStyle,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontFamily: FontFamily? = null,
    text: String? = null,
): Modifier {
    val size = if (fontSize == TextUnit.Unspecified) style.fontSize else fontSize
    if (!size.isSp || (fontFamily ?: style.fontFamily) !== ArtegraSoftFamily) return this
    if (text != null && (text.length > 96 || '\n' in text)) return this
    val px = with(LocalDensity.current) { size.toPx() }
    val resolver = LocalFontFamilyResolver.current
    val face = remember(resolver) { resolver.resolve(ArtegraSoftFamily) }.value as? Typeface
    val center = remember(text, px, face) {
        if (text == null || face == null) px * CapCenter else metrics.get()!!.center(text, face, px)
    }
    return layout { measurable, constraints ->
        val line = measurable.measure(constraints)
        val shift = labelOffsetPx(line.height, line[FirstBaseline], line[LastBaseline], px, center)
        layout(line.width, line.height) { line.place(0, shift) }
    }
}
