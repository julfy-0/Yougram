package app.yougram.feature.chat.ui

import app.yougram.core.i18n.tr
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.mutableFloatStateOf
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.view.Surface
import android.view.TextureView
import android.graphics.Outline
import android.view.View
import android.view.ViewOutlineProvider
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import app.yougram.core.ui.component.LoadingIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import app.yougram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.yougram.core.ui.DeviceTier
import app.yougram.core.ui.rememberDeviceTier
import androidx.compose.ui.viewinterop.AndroidView
import app.yougram.core.ui.component.rememberFileBitmap
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.chat.data.MediaItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf

/** Голосовые и кружки меньше этого размера скачиваются сами, как в официальном клиенте. */
private const val AutoDownloadLimit = 8L shl 20
private const val WaveBars = 28

private fun formatDuration(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

/** Раскладывает 5-битную волну TDLib в [bars] столбиков высотой 0..1. */
private fun decodeWaveform(data: ByteArray?, bars: Int): FloatArray {
    val total = if (data == null) 0 else data.size * 8 / 5
    if (data == null || total == 0) return FloatArray(bars) { 0.25f }
    val values = IntArray(total) { i ->
        var v = 0
        for (b in 0 until 5) {
            val bit = i * 5 + b
            if (((data[bit / 8].toInt() shr (bit % 8)) and 1) == 1) v = v or (1 shl b)
        }
        v
    }
    return FloatArray(bars) { k ->
        val from = k * total / bars
        val to = minOf(total, maxOf(from + 1, (k + 1) * total / bars))
        var max = 0
        for (j in from until to) max = maxOf(max, values[j])
        (max / 31f).coerceIn(0.12f, 1f)
    }
}

/** Голосовое сообщение: кнопка, волна с прогрессом, длительность. */
@Composable
fun VoiceNoteRow(
    media: MediaItem, viewModel: ChatViewModel, full: FileState, mine: Boolean, meta: @Composable () -> Unit,
) {
    val current by AudioPlayback.current.collectAsState()
    val playing by AudioPlayback.playing.collectAsState()
    val progress by AudioPlayback.progress.collectAsState()
    val isCurrent = current == media.fileId
    val active = isCurrent && playing

    LaunchedEffect(media.fileId) {
        if (media.size in 1..AutoDownloadLimit) viewModel.autoDownload(media.fileId, 8, media.size)
    }
    LaunchedEffect(active) {
        while (active) {
            AudioPlayback.tick()
            delay(100)
        }
    }

    val bars = remember(media.waveform) { decodeWaveform(media.waveform, WaveBars) }
    val lowTier = rememberDeviceTier() == DeviceTier.Low
    val motion = MaterialTheme.motionScheme
    val iconFadeSpec: FiniteAnimationSpec<Float> = if (lowTier) tween(100) else motion.defaultEffectsSpec()
    val ink = androidx.compose.material3.LocalContentColor.current
    val button = if (mine) ink else MaterialTheme.colorScheme.primary
    val rest = ink.copy(alpha = .6f)
    val sunny = MaterialShapes.Sunny.toShape()
    var drag by remember(media.fileId) { mutableStateOf<Float?>(null) }
    var pending by remember(media.fileId) { mutableStateOf<Float?>(null) }
    fun seek(fraction: Float) {
        val path = full.path
        if (path == null) {
            pending = fraction
            if (!full.active) viewModel.download(media.fileId, 16)
        } else AudioPlayback.seek(media.fileId, path, fraction, viewModel.chatId)
    }
    LaunchedEffect(full.path) {
        val path = full.path ?: return@LaunchedEffect
        pending?.let { AudioPlayback.seek(media.fileId, path, it, viewModel.chatId) }
        pending = null
    }

    Row(
        Modifier.padding(horizontal = 8.dp, vertical = 6.dp).width(230.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(42.dp).clip(sunny).background(button)
                .clickable(role = Role.Button) {
                    val path = full.path
                    when {
                        path != null -> AudioPlayback.toggle(media.fileId, path, viewModel.chatId)
                        !full.active -> viewModel.download(media.fileId, 16)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val tint = if (mine) app.yougram.core.ui.theme.messageColors(true).background.copy(alpha = 1f) else MaterialTheme.colorScheme.onPrimary
            val state = when {
                full.active -> 0
                full.path == null -> 1
                active -> 2
                else -> 3
            }
            Crossfade(targetState = state, animationSpec = iconFadeSpec, label = "voiceIcon") { st ->
                when (st) {
                    0 -> LoadingIndicator(Modifier.size(28.dp), color = tint)
                    1 -> Icon(Icons.Filled.Download, tr("Скачать"), tint = tint)
                    2 -> Icon(Icons.Rounded.Pause, tr("Пауза"), Modifier.size(19.dp), tint = tint)
                    else -> Icon(Icons.Rounded.PlayArrow, tr("Воспроизвести"), Modifier.size(19.dp), tint = tint)
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp)) {
            val shown = drag ?: if (isCurrent) progress else 0f
            Canvas(Modifier.fillMaxWidth().height(28.dp)
                .pointerInput(media.fileId, full.path) {
                    detectHorizontalDragGestures(
                        onDragStart = { drag = (it.x / size.width).coerceIn(0f, 1f) },
                        onDragCancel = { drag = null },
                        onDragEnd = { drag?.let { seek(it) }; drag = null },
                    ) { change, _ ->
                        change.consume()
                        drag = (change.position.x / size.width).coerceIn(0f, 1f)
                    }
                }
                .pointerInput(media.fileId, full.path) {
                    detectTapGestures { seek((it.x / size.width).coerceIn(0f, 1f)) }
                }) {
                val step = size.width / WaveBars
                val width = (step - 2.dp.toPx()).coerceAtLeast(1f)
                bars.forEachIndexed { i, level ->
                    val h = size.height * level.coerceIn(.18f, 1f)
                    val fill = (shown * WaveBars - i).coerceIn(0f, 1f)
                    drawRoundRect(
                        color = androidx.compose.ui.graphics.lerp(rest, ink, fill),
                        topLeft = Offset(i * step, (size.height - h) / 2f),
                        size = Size(width, h), cornerRadius = CornerRadius(width / 2f),
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val seconds = if (isCurrent || drag != null) (media.duration * shown).toInt() else media.duration
                Text("%02d:%02d".format(seconds / 60, seconds % 60), style = MaterialTheme.typography.labelSmall,
                    color = ink.copy(alpha = .6f), maxLines = 1)
                Spacer(Modifier.weight(1f))
                meta()
            }
        }
    }
}

/** Видеосообщение-кружок: превью, по нажатию играет прямо в круге. */
@Composable
fun VideoNoteView(media: MediaItem, viewModel: ChatViewModel, full: FileState) {
    val preview by remember(media.previewFileId) {
        media.previewFileId?.let(viewModel::fileState) ?: flowOf(FileState())
    }.collectAsState(FileState())
    LaunchedEffect(media.previewFileId) {
        media.previewFileId?.let { viewModel.autoDownload(it, 16) }
    }
    LaunchedEffect(media.fileId) {
        if (media.size in 1..AutoDownloadLimit) viewModel.autoDownload(media.fileId, 8, media.size)
    }
    val mini = remember(media.miniThumb) {
        media.miniThumb?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
    }
    val previewBitmap = rememberFileBitmap(preview.path, 512)
    val current by AudioPlayback.current.collectAsState()
    val audioPlaying by AudioPlayback.playing.collectAsState()
    val progress by AudioPlayback.progress.collectAsState()
    val isCurrent = current == media.fileId
    val playing = isCurrent && audioPlaying
    LaunchedEffect(playing) {
        while (playing) {
            AudioPlayback.tick()
            delay(50)
        }
    }
    // Прогресс воспроизведения 0..1 для кольца вокруг кружка.
    val playProgress = if (isCurrent) progress else 0f
    val shownPlayProgress by animateFloatAsState(playProgress, tween(120, easing = LinearEasing), label = "roundPlayProgress")

    val lowTier = rememberDeviceTier() == DeviceTier.Low
    val motion = MaterialTheme.motionScheme
    val cornerSpec: FiniteAnimationSpec<Dp> = if (lowTier) snap() else motion.fastSpatialSpec()
    val fadeSpec: FiniteAnimationSpec<Float> = if (lowTier) tween(100) else motion.defaultEffectsSpec()
    // Как у голосового: в покое «квадрат со скруглением», при воспроизведении — круг.
    val buttonCorner by animateDpAsState(if (playing) 24.dp else 12.dp, cornerSpec, label = "roundButtonCorner")
    val overlayAlpha by animateFloatAsState(if (playing) 0f else 1f, fadeSpec, label = "roundOverlayAlpha")

    // Во всю ширину строки (отступы слева и справа одинаковые). На широких и низких экранах ограничиваем по высоте.
    val maxSide = minOf(480f, LocalConfiguration.current.screenHeightDp * 0.6f).dp
    // В покое кружок компактный, на всю ширину вырастает только во время воспроизведения.
    val side by animateDpAsState(
        if (playing) maxSide else minOf(220.dp, maxSide),
        if (lowTier) snap() else motion.defaultSpatialSpec(),
        label = "roundSide",
    )
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
    Box(
        Modifier
            .widthIn(max = side.coerceAtLeast(0.dp))
            .fillMaxWidth()
            .aspectRatio(1f),
        contentAlignment = Alignment.Center,
    ) {
        if (isCurrent || full.active) {
            // Кольцо = прогресс: при воспроизведении — сколько проиграно, при загрузке — сколько скачано.
            // Пройденная часть волнистая, оставшаяся — ровная дорожка.
            app.yougram.core.ui.component.CircularWavyProgressIndicator(
                progress = {
                    if (isCurrent) shownPlayProgress
                    else if (full.total > 0) full.downloaded.toFloat() / full.total else 0f
                },
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 4.dp,
                wavelength = 40.dp,
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .padding(7.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clickable {
                    val path = full.path
                    when {
                        path != null -> AudioPlayback.toggle(media.fileId, path, viewModel.chatId, video = true)
                        !full.active -> viewModel.download(media.fileId, 16)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            mini?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            previewBitmap?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            if (isCurrent) androidx.compose.runtime.key(media.fileId) { RoundVideoSurface(media.fileId) }
            Box(
                Modifier
                    .size(48.dp)
                    .graphicsLayer {
                        alpha = overlayAlpha
                        val s = 0.7f + 0.3f * overlayAlpha
                        scaleX = s
                        scaleY = s
                    }
                    .clip(RoundedCornerShape(buttonCorner.coerceAtLeast(0.dp)))
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center,
            ) {
                val st = when {
                    full.active -> 0
                    playing -> 1
                    else -> 2
                }
                Crossfade(targetState = st, animationSpec = fadeSpec, label = "roundIcon") { s ->
                    when (s) {
                        0 -> LoadingIndicator(Modifier.size(36.dp), color = Color.White)
                        1 -> Icon(Icons.Rounded.Pause, null, tint = Color.White, modifier = Modifier.size(28.dp))
                        else -> Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                }
            }
            Text(
                formatDuration(media.duration),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer { alpha = overlayAlpha }
                    .padding(bottom = 14.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
            )
        }
    }
    }
}

/** Окно в общий плеер: сам плеер живёт в [AudioPlayback] и не умирает вместе с этим view. */
@Composable
private fun RoundVideoSurface(fileId: Int) {
    AndroidView(
        // Compose-clip не всегда обрезает TextureView: всё, что вне круга, стираем из его слоя.
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val outside = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRect(size.toRect())
                    addOval(size.toRect())
                }
                drawPath(outside, Color.Black, blendMode = BlendMode.Clear)
            },
        factory = { context ->
            TextureView(context).apply {
                // До первого кадра видно превью, а не чёрный прямоугольник.
                isOpaque = false
                outlineProvider = object : ViewOutlineProvider() {
                    override fun getOutline(view: View, outline: Outline) = outline.setOval(0, 0, view.width, view.height)
                }
                clipToOutline = true
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    private var surface: Surface? = null

                    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
                        surface = Surface(texture).also { AudioPlayback.attach(fileId, it) }
                    }

                    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = Unit
                    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
                        surface?.let {
                            AudioPlayback.detach(it)
                            it.release()
                        }
                        surface = null
                        return true
                    }
                    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
                }
            }
        },
    )
}
