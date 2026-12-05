package app.yougram.feature.chat.ui

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.transformer.Effects
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Crop
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Длительность видео в мс; 0 — не удалось определить. */
internal suspend fun videoDurationMs(path: String): Long = withContext(Dispatchers.IO) {
    runCatching {
        MediaMetadataRetriever().run {
            try {
                setDataSource(path)
                extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            } finally {
                release()
            }
        }
    }.getOrDefault(0L)
}

/** Размер кадра видео после поворота, как его видит зритель (ширина, высота); null — не удалось определить. */
internal suspend fun videoDisplaySize(path: String): Pair<Int, Int>? = withContext(Dispatchers.IO) {
    runCatching {
        MediaMetadataRetriever().run {
            try {
                setDataSource(path)
                val w = extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: return@runCatching null
                val h = extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: return@runCatching null
                val rot = extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                if (rot == 90 || rot == 270) h to w else w to h
            } finally {
                release()
            }
        }
    }.getOrNull()
}

/** Кадр видео в момент [timeMs] (с учётом поворота); null — не удалось получить. Для превью выбранного места. */
internal suspend fun videoFrameAt(path: String, timeMs: Long): android.graphics.Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        MediaMetadataRetriever().run {
            try {
                setDataSource(path)
                getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } finally {
                release()
            }
        }
    }.getOrNull()
}

/** Качество при сжатии: короткая сторона кадра и целевой битрейт. [side] == 0 — без сжатия. */
internal enum class VideoQuality(val label: String, val side: Int, val bitrate: Int) {
    ORIGINAL("Исходное", 0, 0),
    P720("720p", 720, 2_500_000),
    P480("480p", 480, 1_200_000),
    P360("360p", 360, 700_000),
}

/**
 * Обрезка по времени, кадрирование, сжатие и, при [mute], удаление звука (Media3 Transformer). Вызывать с главного потока.
 * [crop] — область кадра в долях (0..1, начало слева сверху), null — весь кадр; [size] — размер кадра для расчёта
 * итогового разрешения. Возвращает путь к новому файлу или null при ошибке.
 */
@OptIn(UnstableApi::class)
internal suspend fun exportVideo(
    context: Context, path: String, startMs: Long, endMs: Long, mute: Boolean,
    crop: androidx.compose.ui.geometry.Rect? = null,
    size: Pair<Int, Int>? = null,
    quality: VideoQuality = VideoQuality.ORIGINAL,
): String? =
    suspendCancellableCoroutine { cont ->
        val out = File(File(path).parentFile, "edited_${System.currentTimeMillis()}.mp4")
        val transformer = runCatching {
            val item = MediaItem.Builder()
                .setUri(Uri.fromFile(File(path)))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder().setStartPositionMs(startMs).setEndPositionMs(endMs).build(),
                )
                .build()
            val effects = ArrayList<Effect>()
            // Размер итогового кадра в пикселях после кадрирования.
            var outW = size?.first?.toFloat()
            var outH = size?.second?.toFloat()
            if (crop != null) {
                // Crop принимает границы в нормализованных координатах устройства: −1..1, ось Y вверх.
                effects += Crop(crop.left * 2f - 1f, crop.right * 2f - 1f, 1f - crop.bottom * 2f, 1f - crop.top * 2f)
                outW = outW?.times(crop.width)
                outH = outH?.times(crop.height)
            }
            var bitrate = 0
            if (quality != VideoQuality.ORIGINAL && outW != null && outH != null) {
                val shortSide = min(outW, outH)
                if (shortSide > quality.side) {
                    val k = quality.side / shortSide
                    // Чётные размеры: энкодерам H.264 нечётные не нравятся.
                    val w = ((outW * k).roundToInt() / 2 * 2).coerceAtLeast(2)
                    val h = ((outH * k).roundToInt() / 2 * 2).coerceAtLeast(2)
                    effects += Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT)
                }
                bitrate = quality.bitrate
            }
            val edited = EditedMediaItem.Builder(item)
                .setRemoveAudio(mute)
                .apply { if (effects.isNotEmpty()) setEffects(Effects(emptyList(), effects)) }
                .build()
            Transformer.Builder(context)
                .apply {
                    if (bitrate > 0) {
                        setEncoderFactory(
                            DefaultEncoderFactory.Builder(context)
                                .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(bitrate).build())
                                .build(),
                        )
                    }
                }
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (cont.isActive) cont.resume(out.absolutePath)
                    }

                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                        out.delete()
                        if (cont.isActive) cont.resume(null)
                    }
                })
                .build()
                .also { it.start(edited, out.absolutePath) }
        }.getOrNull()
        if (transformer == null) {
            if (cont.isActive) cont.resume(null)
        } else {
            cont.invokeOnCancellation { runCatching { transformer.cancel() } }
        }
    }
