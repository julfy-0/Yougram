package app.yougram.feature.chat.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import app.yougram.core.i18n.UiText as Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.yougram.core.i18n.tr
import app.yougram.core.ui.SecureWindowEffect
import app.yougram.core.ui.component.FileAvatar
import app.yougram.core.ui.rememberReduceMotion
import app.yougram.feature.chat.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun ReactionPreview(
    peek: ReactionPeek, item: ReactionItem, channel: Boolean, viewModel: ChatViewModel,
    onProfile: (Long) -> Unit, onDismiss: () -> Unit,
) {
    val reduced = rememberReduceMotion()
    val progress = remember(peek) { Animatable(if (reduced) 1f else 0f) }
    val scope = rememberCoroutineScope()
    var closing by remember(peek) { mutableStateOf(false) }
    LaunchedEffect(peek) { if (!reduced) progress.animateTo(1f, tween(320)) }
    fun close(key: Long? = null) {
        if (closing) return
        closing = true
        scope.launch {
            if (!reduced) progress.animateTo(0f, tween(180))
            onDismiss()
            if (key != null) onProfile(key)
        }
    }

    Dialog(onDismissRequest = { close() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        SecureWindowEffect()
        DialogWindowBlur(radius = 0.dp, dim = .18f)
        val density = LocalDensity.current
        var root by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        BoxWithConstraints(
            Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { close() }
                .safeDrawingPadding().padding(12.dp).onGloballyPositioned { root = it.positionOnScreen() },
        ) {
            val fetch = item.mayLoadSenders(channel)
            val showPeople = fetch || (!channel && item.emoji != PAID_REACTION && item.recentSenders.isNotEmpty())
            val icon = minOf(140.dp, maxHeight * if (showPeople) .36f else .65f, maxWidth * .72f)
            val cardW = minOf(maxWidth, if (showPeople) 252.dp else icon + 16.dp)
            val listH = minOf(284.dp, (maxHeight - icon - 62.dp).coerceAtLeast(0.dp),
                16.dp + 50.dp * item.count.coerceIn(1, 6))
            val height = icon + 54.dp + if (showPeople) listH else 0.dp
            val local = peek.chip.center - root
            val left = (with(density) { local.x.toDp() } - cardW / 2).coerceIn(0.dp, maxWidth - cardW)
            val top = (with(density) { local.y.toDp() } - icon - 22.dp)
                .coerceIn(0.dp, (maxHeight - height).coerceAtLeast(0.dp))
            Column(Modifier.offset(left, top).width(cardW),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(icon).graphicsLayer {
                    val p = progress.value
                    val k = 18.dp.toPx() / size.width
                    scaleX = k + (1f - k) * p
                    scaleY = scaleX
                    translationX = (local.x - (left + cardW / 2).toPx()) * (1f - p)
                    translationY = (local.y - top.toPx() - size.height / 2) * (1f - p)
                }, contentAlignment = Alignment.Center) {
                    ReactionIcon(peek.emoji, viewModel.emojiRepository, icon * .86f, animate = !reduced)
                }
                Column(Modifier.graphicsLayer {
                    alpha = progress.value
                    scaleX = .85f + .15f * progress.value
                    scaleY = scaleX
                }, horizontalAlignment = Alignment.CenterHorizontally) {
                    val colors = MaterialTheme.colorScheme
                    Row(Modifier.padding(vertical = 6.dp)
                        .background(if (item.chosen) colors.primaryContainer else colors.surfaceContainerHigh, CircleShape)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        ReactionIcon(peek.emoji, viewModel.emojiRepository, 18.dp)
                        Text(item.count.toString(), style = MaterialTheme.typography.labelLarge,
                            color = if (item.chosen) colors.onPrimaryContainer else colors.onSurface)
                    }
                    if (showPeople) key(peek, fetch) {
                        ReactorList(peek.id, item, fetch, viewModel, Modifier.heightIn(max = listH)) { close(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReactorList(
    messageId: Long, item: ReactionItem, fetch: Boolean, viewModel: ChatViewModel, modifier: Modifier, open: (Long) -> Unit,
) {
    val senders by viewModel.senders.collectAsState()
    var page by remember { mutableStateOf(ReactorPage(item.recentSenders, "")) }
    var load by remember { mutableStateOf(fetch) }
    var failed by remember { mutableStateOf(false) }
    if (load) LaunchedEffect(page.nextOffset) {
        try {
            val next = viewModel.reactionSenders(messageId, item.emoji, page.nextOffset)
            page = if (page.nextOffset.isEmpty()) next else page.append(next)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        }
        load = false
    }
    if (page.ids.isEmpty() && !load && !failed) return
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        LazyColumn(modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 8.dp)) {
            items(page.ids.distinct(), key = { it }) { id ->
                LaunchedEffect(id) { viewModel.ensureSender(id) }
                val person = senders[id]
                Row(Modifier.fillMaxWidth().clickable { open(id) }.heightIn(min = 50.dp)
                    .padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FileAvatar(person?.name.orEmpty(), person?.avatarFileId, viewModel::fileState, size = 36.dp)
                    Text(person?.name ?: tr("Пользователь"), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall)
                }
            }
            if (failed) item {
                TextButton(onClick = { failed = false; load = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(tr("Повторить"))
                }
            } else if (load || page.nextOffset.isNotBlank()) item {
                LaunchedEffect(page.nextOffset) { load = true }
                Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                }
            }
        }
    }
}
