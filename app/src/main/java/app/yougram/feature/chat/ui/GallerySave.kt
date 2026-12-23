package app.yougram.feature.chat.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.yougram.core.i18n.tr
import app.yougram.feature.chat.data.MediaItem
import kotlinx.coroutines.launch

internal val MediaItem.gallerySaveAllowed: Boolean
    get() = visual && allowSave && !ephemeral

internal fun ChatGallery.savableAlbum(index: Int): List<MediaItem> {
    val page = pages.getOrNull(index) ?: return emptyList()
    if (!page.media.gallerySaveAllowed) return emptyList()
    val start = index - page.number + 1
    val album = pages.subList(start, start + page.count)
    if (album.any { !it.media.gallerySaveAllowed }) return listOf(page.media)
    return album.map { it.media }
}

/** Used by both the gallery toolbar and the video overlay. */
@Composable
internal fun gallerySaveAction(
    current: MediaItem,
    album: List<MediaItem>,
    resolve: suspend (MediaItem) -> String?,
): (() -> Unit)? {
    if (album.isEmpty()) return null
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var picking by remember(current) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    fun save(all: Boolean) {
        picking = false
        if (busy) return
        busy = true
        val files = if (all) album else listOf(current)
        scope.launch {
            try {
                Toast.makeText(context, tr("Сохраняю…"), Toast.LENGTH_SHORT).show()
                var saved = 0
                for (file in files) {
                    val path = resolve(file) ?: continue
                    if (saveMedia(context, path, file)) saved++
                }
                val result = when (saved) {
                    0 -> tr("Не удалось сохранить")
                    files.size -> tr("Сохранено в галерею")
                    else -> tr("Сохранено {0} из {1}", saved, files.size)
                }
                Toast.makeText(context, result, Toast.LENGTH_SHORT).show()
            } finally { busy = false }
        }
    }
    if (picking) SaveChoice(album.size, { picking = false }, ::save)
    return { if (!busy) { if (album.size > 1) picking = true else save(false) } }
}

@Composable
private fun SaveChoice(total: Int, onDismiss: () -> Unit, onPick: (Boolean) -> Unit) {
    val ink = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(ink.surfaceContainer).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(Modifier.padding(start = 12.dp, top = 6.dp)) {
                Text(tr("Сохранить в галерею"), color = ink.onSurface, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(tr("Файлов в альбоме — {0}", total), fontSize = 13.sp, color = ink.onSurfaceVariant)
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                SaveChoiceRow(tr("Только этот"), Icons.Rounded.ArrowDownward, RoundedCornerShape(20.dp, 20.dp, 5.dp, 5.dp)) { onPick(false) }
                SaveChoiceRow(tr("Все {0}", total), Icons.Rounded.Style, RoundedCornerShape(5.dp, 5.dp, 20.dp, 20.dp)) { onPick(true) }
            }
            SaveChoiceRow(tr("Отмена"), Icons.Rounded.Close, RoundedCornerShape(20.dp), true, onDismiss)
        }
    }
}

@Composable
private fun SaveChoiceRow(text: String, icon: ImageVector, shape: RoundedCornerShape, dim: Boolean = false, onClick: () -> Unit) {
    val ink = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(shape).background(ink.surfaceContainerHigh).clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 13.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(20.dp), tint = if (dim) ink.onSurfaceVariant else ink.primary)
        Text(text, fontSize = 16.sp, color = if (dim) ink.onSurfaceVariant else ink.onSurface)
    }
}
