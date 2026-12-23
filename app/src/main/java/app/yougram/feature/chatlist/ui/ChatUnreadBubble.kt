package app.yougram.feature.chatlist.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import app.yougram.core.ui.component.CenteredLabel
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import app.yougram.core.i18n.tr
import kotlin.math.roundToInt

@Composable
internal fun ChatUnreadBubble(count: Int, fill: Color, ink: Color) {
    val label = tr("Непрочитанные сообщения") + " " + count
    Box(
        Modifier
            .clearAndSetSemantics { contentDescription = label }
            .drawBehind {
                val inset = 2.dp.roundToPx().toFloat()
                val rtl = layoutDirection == LayoutDirection.Rtl
                val height = size.height
                drawRoundRect(
                    color = fill,
                    topLeft = Offset(if (rtl) 0f else inset, 0f),
                    size = Size(size.width - inset, height),
                    cornerRadius = CornerRadius(height / 2),
                )
                fun x(fromStart: Float) = if (rtl) size.width - fromStart else fromStart
                val tail = Path().apply {
                    moveTo(x(inset + 2.5.dp.toPx()), height - 7.dp.toPx())
                    cubicTo(
                        x(inset + 2.dp.toPx()), height - 3.dp.toPx(),
                        x(inset), height - 1.dp.toPx(),
                        x(0f), height - 0.5.dp.toPx(),
                    )
                    quadraticTo(
                        x(inset + 4.dp.toPx()), height,
                        x(inset + 8.dp.toPx()), height - 2.dp.toPx(),
                    )
                    close()
                }
                drawPath(tail, fill)
            }
            .layout { measurable, constraints ->
                val inset = 2.dp.roundToPx()
                val bubbleConstraints = constraints.offset(horizontal = -inset)
                val content = measurable.measure(bubbleConstraints.copy(minWidth = 0, minHeight = 0))
                val minDiameter = maxOf(23.dp.roundToPx(), content.height)
                val diameter = if (count < 10) maxOf(minDiameter, content.width) else minDiameter
                val height = bubbleConstraints.constrainHeight(diameter)
                val bodyWidth = if (count < 10) height else maxOf(height + 4.dp.roundToPx(), content.width)
                val width = bubbleConstraints.constrainWidth(bodyWidth) + inset
                layout(width, height) {
                    content.placeRelative(
                        inset + ((width - inset - content.width) / 2f).roundToInt(),
                        (height - content.height) / 2,
                    )
                }
            }
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        CenteredLabel(
            if (count > 999) "999+" else "$count",
            MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            ink,
        )
    }
}
