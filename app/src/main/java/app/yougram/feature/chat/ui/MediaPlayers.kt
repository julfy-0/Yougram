package app.yougram.feature.chat.ui

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.model.LottieCompositionCache
import com.airbnb.lottie.compose.LottieConstants
import java.io.File
import java.util.zip.GZIPInputStream
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun TextureView.fit(videoW: Int, videoH: Int, crop: Boolean) {
    val vw = width.toFloat()
    val vh = height.toFloat()
    if (videoW <= 0 || videoH <= 0 || vw <= 0f || vh <= 0f) return
    val scale = if (crop) max(vw / videoW, vh / videoH) else min(vw / videoW, vh / videoH)
    val matrix = Matrix().apply { setScale(videoW * scale / vw, videoH * scale / vh, vw / 2f, vh / 2f) }
    setTransform(matrix)
}

/** Беззвучное зацикленное видео (GIF-анимации, WEBM-стикеры). */
@Composable
fun LoopingVideo(
    path: String,
    modifier: Modifier = Modifier,
    muted: Boolean = true,
    crop: Boolean = true,
    /** Вызывается, когда первый кадр видео реально показан (подложку-превью можно убирать). */
    onReady: () -> Unit = {},
) {
    val readyState = androidx.compose.runtime.rememberUpdatedState(onReady)
    val player = remember(path) { MediaPlayer() }
    DisposableEffect(player) { onDispose { runCatching { player.release() } } }
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = false
                val view = this
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
                        runCatching {
                            player.setSurface(Surface(texture))
                            player.setDataSource(path)
                            player.isLooping = true
                            if (muted) player.setVolume(0f, 0f)
                            player.setOnVideoSizeChangedListener { _, vw, vh -> view.fit(vw, vh, crop) }
                            player.setOnPreparedListener { it.start() }
                            player.setOnErrorListener { _, _, _ -> true }
                            player.setOnInfoListener { _, what, _ ->
                                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) readyState.value()
                                false
                            }
                            player.prepareAsync()
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) {
                        runCatching { view.fit(player.videoWidth, player.videoHeight, crop) }
                    }

                    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean = true
                    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
                }
            }
        },
    )
}

// Декодируем прямо из gzip. Ограничиваем число одновременных разборов при открытии сетки.
private val stickerDecoder = Dispatchers.IO.limitedParallelism(2)

private fun loadSticker(path: String): LottieComposition? {
    val file = File(path)
    val cacheKey = "tgs:$path:${file.length()}:${file.lastModified()}"
    LottieCompositionCache.getInstance().get(cacheKey)?.let { return it }
    return file.inputStream().buffered().use { source ->
        GZIPInputStream(source).use { stream ->
            LottieCompositionFactory.fromJsonInputStreamSync(stream, cacheKey).value
        }
    }
}

/** Анимированный стикер .tgs (gzip-JSON Lottie). */
@Composable
fun TgsSticker(
    path: String,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    onError: () -> Unit = {},
    onReady: () -> Unit = {},
) = androidx.compose.runtime.key(path) {
    val result by produceState<Result<LottieComposition?>?>(null) {
        value = withContext(stickerDecoder) { runCatching { loadSticker(path) } }
    }
    val composition = result?.getOrNull()
    LaunchedEffect(result) {
        if (result != null) {
            if (composition == null) onError() else onReady()
        }
    }
    if (composition != null) {
        if (animate) {
            LottieAnimation(composition = composition, iterations = LottieConstants.IterateForever, modifier = modifier)
        } else {
            LottieAnimation(composition = composition, progress = { 0f }, modifier = modifier)
        }
    }
}
