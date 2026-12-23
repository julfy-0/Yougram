package app.yougram.core.ui.component

import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.roundToInt

/** Центрируем видимую букву или число, включая шрифты с нестандартными выносными элементами. */
@Composable
internal fun CenteredLabel(
    label: String,
    style: TextStyle,
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal? = Alignment.CenterHorizontally,
) {
    val typeface = LocalFontFamilyResolver.current.resolve(
        style.fontFamily, style.fontWeight ?: FontWeight.Normal,
        style.fontStyle ?: FontStyle.Normal, style.fontSynthesis ?: FontSynthesis.All,
    ).value as? Typeface
    val px = with(LocalDensity.current) { style.fontSize.toPx() }
    val spacing = with(LocalDensity.current) {
        when {
            style.letterSpacing.isSp -> style.letterSpacing.toPx() / px
            style.letterSpacing.isEm -> style.letterSpacing.value
            else -> 0f
        }
    }
    val bounds = remember(label, typeface, px, spacing, horizontalAlignment) {
        val ink = Rect()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.typeface = typeface
        paint.textSize = px
        paint.letterSpacing = spacing
        paint.getTextBounds(label, 0, label.length, ink)
        // Для крупного заголовка измеряем сам контур без полей растеризации.
        if (horizontalAlignment == Alignment.Start && label.isNotEmpty()) {
            val path = Path()
            paint.getTextPath(label, 0, label.length, 0f, 0f, path)
            val outline = RectF()
            @Suppress("DEPRECATION")
            path.computeBounds(outline, true)
            outline.takeUnless { it.isEmpty } ?: RectF(ink)
        } else RectF(ink)
    }
    Text(
        label, style = style, color = color, maxLines = 1, softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.layout { measurable, constraints ->
            val text = measurable.measure(constraints)
            val baseline = text[FirstBaseline]
            val dy = if (!bounds.isEmpty && baseline != AlignmentLine.Unspecified) {
                (text.height / 2f - baseline - bounds.centerY()).roundToInt()
            } else 0
            // Границы глифа измерены от физического левого края, в том числе в RTL.
            val dx = when {
                bounds.isEmpty -> 0
                horizontalAlignment == Alignment.CenterHorizontally && bounds.width() <= text.width ->
                    (text.width / 2f - bounds.centerX()).roundToInt()
                // При усечении ширина всей строки больше видимой, сдвигать её по правому краю нельзя.
                horizontalAlignment == Alignment.Start && layoutDirection == LayoutDirection.Ltr -> -bounds.left.roundToInt()
                horizontalAlignment == Alignment.Start && bounds.width() <= text.width -> text.width - bounds.right.roundToInt()
                else -> 0
            }
            layout(text.width, text.height) { text.place(dx, dy) }
        },
    )
}
