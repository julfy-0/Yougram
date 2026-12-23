@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.core.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text

/** A short trail and three Material shapes. Drawn once per composition, with no animation loop. */
@Composable
internal fun ExpressiveScene(icon: ImageVector, modifier: Modifier = Modifier, error: Boolean = false, tilted: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val badge = when {
            error -> MaterialShapes.Cookie6Sided
            tilted -> MaterialShapes.Cookie12Sided
            else -> MaterialShapes.Cookie9Sided
    }.toShape()
    ExpressiveArtwork(modifier) {
        Box(Modifier.size(92.dp).background(if (error) scheme.errorContainer else scheme.primary, badge),
            contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(42.dp).rotate(if (tilted) -26f else 0f),
                tint = if (error) scheme.onErrorContainer else scheme.onPrimary)
        }
    }
}

@Composable
internal fun ExpressiveArtwork(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val flower = MaterialShapes.Clover4Leaf.toShape()
    val sparkle = MaterialShapes.SoftBurst.toShape()
    Box(modifier.width(218.dp).height(104.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(w * .035f, h * .71f)
                cubicTo(w * .24f, h * .94f, w * .27f, h * .18f, w * .52f, h * .48f)
                cubicTo(w * .77f, h * .78f, w * .75f, h * .02f, w * .97f, h * .33f)
            }
            drawPath(path, scheme.primary.copy(alpha = .46f), style = Stroke(
                width = 1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))))
        }
        Box(Modifier.offset(x = (-72).dp, y = (-24).dp).size(28.dp).rotate(-24f).background(scheme.tertiaryContainer, flower))
        Box(Modifier.offset(x = 75.dp, y = 27.dp).size(32.dp).rotate(12f).background(scheme.secondaryContainer, sparkle))
        Box(Modifier.offset(x = (-52).dp, y = 37.dp).size(8.dp).background(scheme.primary, CircleShape))
        Box(Modifier.offset(x = 51.dp, y = (-40).dp).size(7.dp).background(scheme.tertiary, CircleShape))
        content()
    }
}

@Composable
internal fun EmptyPanel(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    error: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(Modifier.widthIn(max = 440.dp).fillMaxWidth(), shape = RoundedCornerShape(32.dp),
            color = colors.surfaceContainer, contentColor = colors.onSurface) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpressiveScene(icon, error = error)
                Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                if (!description.isNullOrBlank()) {
                    Text(description, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center)
                }
                if (actionLabel != null && onAction != null) {
                    FilledTonalButton(onClick = onAction, modifier = Modifier.padding(top = 6.dp).heightIn(min = 48.dp)) {
                        Text(actionLabel, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SectionHeading(title: String, count: Int? = null) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = colors.primary,
            modifier = Modifier.weight(1f, fill = false))
        if (count != null) {
            Text(count.toString(), style = MaterialTheme.typography.labelMedium, color = colors.onSecondaryContainer,
                modifier = Modifier.background(colors.secondaryContainer, CircleShape).padding(horizontal = 9.dp, vertical = 3.dp))
        }
    }
}
