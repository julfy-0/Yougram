package app.yougram.feature.settings.player

import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.settings.player.store.MusicStoreApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext

/** Кэш встроенных обложек файлов с устройства (null в карте не хранится — промахи помним отдельно). */
private object EmbeddedCovers {
    private val cache = object : android.util.LruCache<String, ImageBitmap>(24) {}
    private val misses = HashSet<String>()

    fun load(context: Context, uri: String): ImageBitmap? {
        cache.get(uri)?.let { return it }
        if (uri in misses) return null
        val bmp = runCatching {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(context, Uri.parse(uri))
                val bytes = r.embeddedPicture ?: return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                val opts = BitmapFactory.Options().apply {
                    var s = 1
                    while (bounds.outWidth / (s * 2) >= 1024) s *= 2
                    inSampleSize = s
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
            } finally {
                r.release()
            }
        }.getOrNull()
        if (bmp != null) cache.put(uri, bmp) else synchronized(misses) { misses.add(uri) }
        return bmp
    }
}

/** Кэш обложек треков магазина (по ссылке). Неудачные загрузки помним, чтобы не повторять запрос при каждой перерисовке. */
private object StoreCovers {
    private val cache = object : android.util.LruCache<String, ImageBitmap>(48) {}
    private val misses = HashSet<String>()

    suspend fun load(url: String): ImageBitmap? {
        cache.get(url)?.let { return it }
        if (synchronized(misses) { url in misses }) return null
        val bmp = runCatching {
            val bytes = MusicStoreApi.fetchBytes(url) ?: return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val opts = BitmapFactory.Options().apply {
                var s = 1
                while (bounds.outWidth / (s * 2) >= 1024) s *= 2
                inSampleSize = s
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
        }.getOrNull()
        if (bmp != null) cache.put(url, bmp) else synchronized(misses) { misses.add(url) }
        return bmp
    }
}

/**
 * Обложка трека. Telegram: файл обложки, пока он качается — крошечная заглушка.
 * Устройство: встроенная в теги картинка. Магазин: картинка по ссылке. Без обложки — значок ноты.
 */
@Composable
fun TrackCover(track: MusicTrack?, modifier: Modifier, shape: Shape, iconSize: Dp = 28.dp) {
    val context = LocalContext.current
    val coverId = track?.coverFileId
    val state by remember(coverId) {
        coverId?.let { MusicPlayer.fileState(it) } ?: flowOf(FileState())
    }.collectAsState(FileState())
    LaunchedEffect(coverId, state.path) {
        if (coverId != null && state.path == null && !state.active) MusicPlayer.download(coverId)
    }
    val bitmap by produceState<ImageBitmap?>(null, state.path, track?.id) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val path = state.path
                when {
                    track == null -> null
                    track.source == MusicSource.STORE -> track.coverUrl?.let { StoreCovers.load(it) }
                    track.uri != null -> EmbeddedCovers.load(context, track.uri)
                    path != null -> {
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(path, bounds)
                        val opts = BitmapFactory.Options().apply {
                            var s = 1
                            while (bounds.outWidth / (s * 2) >= 1024) s *= 2
                            inSampleSize = s
                        }
                        BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
                    }
                    else -> track.miniThumb?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
                }
            }.getOrNull()
        }
    }
    Box(
        modifier.clip(shape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        val b = bitmap
        if (b != null) {
            Image(b, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(
                Icons.Filled.MusicNote, contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
