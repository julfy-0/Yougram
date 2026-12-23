package app.yougram.feature.chat.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.yougram.feature.chat.data.MediaItem

internal fun albumRows(count: Int) = when (count) {
    0 -> emptyList()
    1, 2 -> listOf(count)
    3 -> listOf(1, 2)
    else -> listOf(2, 2)
}

@Composable
fun AlbumMedia(items: List<MediaItem>, viewModel: ChatViewModel, onOpen: (Int) -> Unit) {
    if (!items.all { it.visual }) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items.forEachIndexed { i, media ->
                key(i, media.fileId) { MessageMedia(media, viewModel, { onOpen(i) }) }
            }
        }
        return
    }
    // A concealed item must have its own reveal target, even past the first four tiles.
    val collapse = items.none { it.ephemeral || it.spoiler }
    AlbumGrid(items.size, collapse) { i ->
        val media = items[i]
        key(i, media.fileId) {
            MessageMedia(media, viewModel, { onOpen(i) }, tile = true, extra = if (collapse && i == 3) items.size - 4 else 0)
        }
    }
}

@Composable
internal fun AlbumGrid(count: Int, collapse: Boolean, cell: @Composable (Int) -> Unit) {
    Column(
        modifier = Modifier.widthIn(min = 272.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        var offset = 0
        val rows = if (collapse || count <= 4) albumRows(count) else List((count + 1) / 2) {
            minOf(2, count - 2 * it)
        }
        rows.forEach { size ->
            val start = offset
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(size) { column ->
                    Box(Modifier.weight(1f).aspectRatio(1f)) { cell(start + column) }
                }
            }
            offset += size
        }
    }
}
