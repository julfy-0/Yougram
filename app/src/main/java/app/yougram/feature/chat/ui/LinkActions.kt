package app.yougram.feature.chat.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import app.yougram.core.i18n.tr
import app.yougram.core.telegram.telegramUserId
import app.yougram.core.ui.component.Avatar
import app.yougram.core.ui.component.normalizeUrl

internal data class LinkPeer(val id: Long, val name: String, val avatar: String?, val channel: Boolean)

internal fun linkMenuOffset(at: IntOffset, size: IntSize, window: IntSize, gap: Int): IntOffset {
    val below = at.y + gap
    val y = if (below + size.height + gap <= window.height) below else at.y - gap - size.height
    return IntOffset(
        (at.x - size.width / 2).coerceIn(gap, maxOf(gap, window.width - size.width - gap)),
        y.coerceIn(gap, maxOf(gap, window.height - size.height - gap)),
    )
}

@Composable
internal fun LinkActions(
    held: HeldLink,
    resolve: suspend (String) -> LinkPeer?,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onChat: (Long) -> Unit,
    onProfile: (Long) -> Unit,
) {
    val handle = held.value.startsWith('@')
    val userId = telegramUserId(held.value)
    val mention = handle || userId != null
    val address = when {
        handle -> held.value
        userId != null -> held.label
        else -> normalizeUrl(held.value)
    }
    val clipboard = LocalClipboardManager.current
    val gap = with(LocalDensity.current) { 16.dp.roundToPx() }
    val placement = remember(held.anchor, gap) {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize,
                layoutDirection: LayoutDirection, popupContentSize: IntSize) =
                linkMenuOffset(held.anchor, popupContentSize, windowSize, gap)
        }
    }
    var peer by remember(held) { mutableStateOf<LinkPeer?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(held) {
        visible = true
        if (mention) peer = resolve(held.value)
    }
    val progress by animateFloatAsState(if (visible) 1f else 0f, tween(180), label = "linkMenu")
    val scheme = MaterialTheme.colorScheme
    Popup(placement, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        Surface(Modifier.padding(vertical = 8.dp).width(272.dp).graphicsLayer {
            alpha = progress
            scaleX = .92f + .08f * progress
            scaleY = scaleX
        }, shape = RoundedCornerShape(22.dp), color = scheme.surfaceContainerHigh) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
                Text(address, Modifier.padding(horizontal = 16.dp, vertical = 10.dp), style = MaterialTheme.typography.labelLarge,
                    color = scheme.primary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                val target = peer
                val action = when {
                    !mention -> "Открыть ссылку"
                    target == null -> "Открыть профиль"
                    target.channel -> "Перейти в канал"
                    target.id < 0 -> "Перейти в группу"
                    else -> "Написать сообщение"
                }
                DropdownMenuItem(text = { Text(tr(action)) }, leadingIcon = {
                    Icon(if (!mention) Icons.Rounded.OpenInNew else Icons.Rounded.ChatBubbleOutline, null)
                }, onClick = {
                    onDismiss()
                    if (target == null) onOpen() else onChat(target.id)
                })
                DropdownMenuItem(text = { Text(tr(if (mention) "Копировать имя" else "Копировать ссылку")) },
                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) }, onClick = {
                        clipboard.setText(AnnotatedString(address))
                        onDismiss()
                    })
                if (target != null) {
                    HorizontalDivider(Modifier.padding(vertical = 4.dp), color = scheme.outlineVariant)
                    Row(Modifier.fillMaxWidth().clickable { onDismiss(); onProfile(target.id) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Avatar(target.name, target.avatar, size = 40.dp, shape = CircleShape)
                        Column(Modifier.weight(1f)) {
                            Text(target.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(tr(if (target.channel) "Описание канала" else if (target.id < 0) "О группе" else "Профиль"),
                                color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Rounded.ChevronRight, null)
                    }
                }
            }
        }
    }
}
