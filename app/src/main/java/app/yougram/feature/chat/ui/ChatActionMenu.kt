package app.yougram.feature.chat.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import app.yougram.core.i18n.UiText as Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.ui.rememberReduceMotion

internal class ChatAction(
    val title: String,
    val icon: ImageVector,
    val danger: Boolean = false,
    val action: () -> Unit,
)

@Composable
internal fun ChatActionMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    actions: MutableList<ChatAction>.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val reduced = rememberReduceMotion()
    val width = if (LocalDensity.current.fontScale > 1.15f) 276.dp else 222.dp
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        offset = DpOffset((-2).dp, 4.dp),
        modifier = Modifier.widthIn(min = width, max = 300.dp),
        shape = RoundedCornerShape(26.dp),
        containerColor = scheme.surfaceContainer,
        shadowElevation = 0.dp,
    ) {
        val items = buildList(actions)
        val reveal = remember { Animatable(if (reduced) 1f else 0f) }
        LaunchedEffect(reduced) {
            if (reduced) reveal.snapTo(1f)
            else reveal.animateTo(1f, tween(150 + 16 * items.size))
        }
        Column(Modifier.padding(horizontal = 8.dp)) {
            items.forEachIndexed { index, item ->
                val first = index == 0 || items[index - 1].danger != item.danger
                val last = index == items.lastIndex || items[index + 1].danger != item.danger
                if (index != 0) Spacer(Modifier.height(if (first) 18.dp else 3.dp))
                val source = remember { MutableInteractionSource() }
                val pressed by source.collectIsPressedAsState()
                val top = if (first) 20.dp else 6.dp
                val bottom = if (last) 20.dp else 6.dp
                val shape = if (pressed) RoundedCornerShape(8.dp) else RoundedCornerShape(top, top, bottom, bottom)
                val red = Color(0xFFFF3B41)
                Row(
                    Modifier.fillMaxWidth().graphicsLayer {
                        val wave = minOf(items.size, 4)
                        val at = ((reveal.value * items.size - index * (1f - wave.toFloat() / items.size)) / wave)
                            .coerceIn(0f, 1f)
                        alpha = at
                        translationY = (1f - at) * (-6).dp.toPx()
                    }
                        .clip(shape)
                        .background(if (item.danger) red.copy(alpha = 0.20f) else scheme.surfaceContainerHigh)
                        .clickable(interactionSource = source, indication = null, role = Role.Button) {
                            onDismiss()
                            item.action()
                        }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(item.icon, null, Modifier.size(20.dp), tint = if (item.danger) red else scheme.primary)
                    Text(
                        item.title, fontSize = 16.sp, lineHeight = 20.sp,
                        color = if (item.danger) red else scheme.onSurface,
                    )
                }
            }
        }
    }
}
