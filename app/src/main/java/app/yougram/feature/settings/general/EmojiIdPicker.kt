package app.yougram.feature.settings.general

import app.yougram.core.ui.theme.selectionChipColors
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.i18n.Text
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.CustomEmojiSetItem
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.chat.data.StickerFmt
import app.yougram.feature.chat.data.StickerItem
import app.yougram.core.ui.component.rememberFileBitmap

/**
 * Выбор одного премиум-эмодзи по id: вкладка «Рекомендуемые» ([defaults], например статусы или фоны Telegram)
 * и вкладки установленных у пользователя наборов эмодзи. Используется для статуса и эмодзи-фона имени и профиля.
 */
@Composable
fun EmojiIdPicker(
    chats: ChatRepository,
    defaults: suspend () -> List<Long>,
    selected: Long,
    enabled: Boolean,
    onPick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    gridHeight: androidx.compose.ui.unit.Dp = 280.dp,
) {
    var tab by remember { mutableLongStateOf(0L) } // 0 — рекомендуемые, иначе id набора
    val sets by produceState<List<CustomEmojiSetItem>>(emptyList()) {
        value = runCatching { chats.loadCustomEmojiSets() }.getOrDefault(emptyList())
    }
    val ids by produceState<List<Long>?>(null, tab) {
        value = null
        value = if (tab == 0L) runCatching { defaults() }.getOrDefault(emptyList())
        else runCatching { chats.loadCustomEmojiSet(tab).map { it.id } }.getOrDefault(emptyList())
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
            item {
                FilterChip(colors = selectionChipColors(), selected = tab == 0L, onClick = { tab = 0L }, label = { Text("Рекомендуемые") })
            }
            items(sets, key = { it.id }) { set ->
                FilterChip(
                    colors = selectionChipColors(),
                    selected = tab == set.id,
                    onClick = { tab = set.id },
                    label = { Text(set.title.take(14)) },
                    leadingIcon = set.cover?.let { c -> { Box(Modifier.size(20.dp)) { StatusEmoji(chats, c, 20.dp) } } },
                )
            }
        }
        val list = ids
        when {
            list == null -> Text("Загрузка…", style = MaterialTheme.typography.bodyMedium)
            list.isEmpty() -> Text("Здесь пока пусто", style = MaterialTheme.typography.bodyMedium)
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(52.dp),
                modifier = Modifier.fillMaxWidth().height(gridHeight),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(list, key = { it }) { id ->
                    val isSelected = id == selected
                    Surface(
                        onClick = { onPick(id) },
                        enabled = enabled,
                        shape = RoundedCornerShape(if (isSelected) 20.dp else 14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Box(Modifier.size(52.dp).padding(8.dp), contentAlignment = Alignment.Center) {
                            StatusEmoji(chats, id)
                        }
                    }
                }
            }
        }
    }
}

/** Статичное превью премиум-эмодзи (анимация в сетке выбора не нужна). */
@Composable
internal fun StatusEmoji(chats: ChatRepository, id: Long, size: androidx.compose.ui.unit.Dp = 36.dp) {
    val sticker by produceState<StickerItem?>(null, id) { value = chats.customEmoji(id) }
    val s = sticker ?: return
    val fileId = s.thumbFileId?.takeIf { s.format != StickerFmt.STATIC } ?: s.fileId
    LaunchedEffect(fileId) { chats.autoDownload(fileId, 8) }
    val state by remember(fileId) { chats.fileState(fileId) }.collectAsState(FileState())
    val bitmap = rememberFileBitmap(state.path, 128)
    if (bitmap != null) {
        Image(bitmap, null, Modifier.size(size), contentScale = ContentScale.Fit)
    } else if (s.emoji.isNotEmpty()) {
        Text(s.emoji, fontSize = (size.value * 0.66f).sp)
    }
}
