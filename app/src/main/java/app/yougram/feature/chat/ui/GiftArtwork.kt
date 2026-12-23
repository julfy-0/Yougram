package app.yougram.feature.chat.ui

import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.tr
import app.yougram.core.ui.component.rememberFileBitmap
import app.yougram.core.ui.rememberReduceMotion
import app.yougram.feature.chat.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Telegram may omit the thumbnail. Use the actual model even with motion disabled. */
@Composable
internal fun GiftArtwork(
    repository: ChatRepository,
    sticker: StickerItem,
    modifier: Modifier,
    preview: Boolean = false,
    animate: Boolean = preview,
) = key(repository, sticker.fileId, sticker.thumbFileId) {
    val id = sticker.fileId
    val thumbId = sticker.thumbFileId?.takeIf { it > 0 && it != id }
    val full by remember { repository.fileState(id) }.collectAsState(FileState())
    val thumb = thumbId?.let { remember { repository.fileState(it) }.collectAsState(FileState()).value }
    val thumbnail = key(thumb?.path) { rememberFileBitmap(thumb?.path, 256) }
    val play = animate && !rememberReduceMotion()
    var retry by remember { mutableIntStateOf(0) }
    val path = full.path
    var stalled by remember(path, retry, play) { mutableStateOf(false) }
    var ready by remember(path, play) { mutableStateOf(false) }

    LaunchedEffect(thumbId) {
        if (thumbId != null && path == null) repository.autoDownload(thumbId, 8)
    }
    val preferThumbnail = !preview && retry == 0 && !play && thumbId != null
    LaunchedEffect(preview, play, preferThumbnail && thumbnail != null, retry, path) {
        if (path != null) return@LaunchedEffect
        if (preview || retry > 0) {
            if (!full.active) repository.download(id, 16)
        } else {
            if (preferThumbnail) {
                if (thumbnail != null) return@LaunchedEffect
                delay(800)
            }
            repository.autoDownload(id, 8)
        }
    }
    val still = when {
        path == null -> null
        sticker.format == StickerFmt.STATIC -> key(path) { rememberFileBitmap(path, 512) }
        sticker.format == StickerFmt.WEBM && thumbnail == null && !play -> videoPoster(path)
        else -> null
    }
    val poster = still ?: thumbnail
    // Для локального TGS результат сообщает декодер. Таймер скачивания здесь давал ложную ошибку.
    if (!ready && poster == null && (path == null || sticker.format != StickerFmt.TGS)) {
        LaunchedEffect(retry, full.active, path) {
            stalled = false
            if (full.active) return@LaunchedEffect
            delay(6000)
            stalled = true
        }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (!ready) {
            when {
                poster != null -> Image(poster, null, Modifier.fillMaxSize())
                stalled -> IconButton(onClick = { retry++ }) { Icon(Icons.Rounded.Refresh, tr("Повторить")) }
                else -> CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            }
        }
        if (path != null) key(path, retry, play) {
            when (sticker.format) {
                StickerFmt.TGS -> if (play || thumbnail == null || preview || ready) {
                    TgsSticker(path, Modifier.fillMaxSize(), animate = play,
                        onError = { stalled = true }, onReady = { ready = true })
                }
                StickerFmt.WEBM -> if (play) LoopingVideo(path, Modifier.fillMaxSize(), crop = false) { ready = true }
                StickerFmt.STATIC -> Unit
            }
        }
    }
}

@Composable
internal fun videoPoster(path: String): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val reader = MediaMetadataRetriever()
                try {
                    reader.setDataSource(path)
                    reader.frameAtTime?.asImageBitmap()
                } finally {
                    reader.release()
                }
            }.getOrNull()
        }
    }
    return bitmap
}
