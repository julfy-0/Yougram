package app.yougram.feature.stories.ui

import android.net.Uri
import android.view.TextureView
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import app.yougram.core.i18n.tr
import app.yougram.core.ui.component.rememberFileBitmap
import android.media.MediaMetadataRetriever
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

@Composable
private fun storyPlayer(path: String?): ExoPlayer? {
    val context = LocalContext.current.applicationContext
    val player = remember(path) {
        path?.let {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(Uri.fromFile(File(it))))
                repeatMode = Player.REPEAT_MODE_ONE
                prepare()
            }
        }
    }
    DisposableEffect(player) { onDispose { player?.release() } }
    return player
}

@Composable
internal fun StoryStage(media: PreparedMedia, history: StoryHistory, playing: Boolean, transform: Boolean) {
    val edit = history.edit
    val frame = media.frame(edit)
    val video = storyPlayer(media.path.takeIf { media.isVideo })
    val audio = storyPlayer(edit.soundtrack)
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val play = playing && lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    LaunchedEffect(video, edit.muted) { video?.volume = if (edit.muted) 0f else 1f }
    LaunchedEffect(video, audio, play, edit.startMs, edit.endMs, edit.coverMs, edit.musicStart) {
        val start = if (play) edit.startMs else edit.coverMs
        video?.seekTo(start)
        audio?.seekTo(edit.musicStart + start - edit.startMs)
        video?.playWhenReady = play
        audio?.playWhenReady = play
        if (play && (video != null || audio != null)) {
            while (true) {
                delay(48)
                if ((video != null && video.currentPosition >= edit.endMs) ||
                    (video == null && audio != null && audio.currentPosition >= edit.duration + edit.musicStart)) {
                    video?.seekTo(edit.startMs)
                    audio?.seekTo(edit.musicStart)
                }
                if (audio != null && audio.currentPosition < edit.musicStart) audio.seekTo(edit.musicStart)
            }
        }
    }
    val fx = remember(edit.adjust) {
        if (edit.adjust.isIdentity) null else ColorFilter.colorMatrix(ColorMatrix(edit.adjust.matrix().array))
    }
    BoxWithConstraints(Modifier.fillMaxSize()
        .background(Brush.verticalGradient(listOf(Color(media.top), Color(media.bottom))))
        .pointerInput(transform) {
            if (transform) detectTransformGestures { _, pan, scale, _ ->
                val now = history.edit
                history.set(now.copy(crop = media.panZoom(now, scale, pan.x / size.width, pan.y / size.height)), "transform")
            }
        }, contentAlignment = Alignment.Center) {
        val w = maxWidth * (frame.w / edit.crop.zoom)
        val h = maxHeight * (frame.h / edit.crop.zoom)
        val odd = edit.turns % 2 == 1
        val widthPx = constraints.maxWidth
        val heightPx = constraints.maxHeight
        Box(Modifier.requiredSize(if (odd) h else w, if (odd) w else h)
            .graphicsLayer {
                translationX = widthPx * edit.crop.x
                translationY = heightPx * edit.crop.y
                scaleX = if (edit.mirror) -edit.crop.zoom else edit.crop.zoom
                scaleY = edit.crop.zoom
                colorFilter = fx
            }.graphicsLayer { rotationZ = edit.turns * 90f }) {
            if (video != null) {
                AndroidView(factory = { TextureView(it).also(video::setVideoTextureView) }, modifier = Modifier.fillMaxSize())
            } else {
                val image = rememberFileBitmap(media.path, 1800)
                if (image != null) Image(image, tr("Предпросмотр"), Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            }
        }
    }
}

private fun seconds(ms: Long) = String.format(Locale.getDefault(), "%.1f", ms / 1000.0)

@Composable
internal fun VideoCut(media: PreparedMedia, history: StoryHistory, pause: () -> Unit) {
    val e = history.edit
    val total = media.durationMs
    val scheme = MaterialTheme.colorScheme
    val frames = remember(media.path) { mutableStateListOf<ImageBitmap>() }
    LaunchedEffect(media.path) {
        val retriever = MediaMetadataRetriever()
        try {
            withContext(Dispatchers.IO) { retriever.setDataSource(media.path) }
            repeat(9) { i ->
                val thumb = withContext(Dispatchers.IO) {
                    retriever.getScaledFrameAtTime(total * i * 1000L / 9,
                        MediaMetadataRetriever.OPTION_CLOSEST, 160, 160)
                }
                if (thumb != null) frames += thumb.asImageBitmap()
            }
        } catch (_: IllegalArgumentException) {
            // Seeking remains available for sources without retrievable thumbnails.
        } catch (_: IllegalStateException) {
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
        } finally {
            withContext(Dispatchers.IO + kotlinx.coroutines.NonCancellable) { runCatching { retriever.release() } }
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${seconds(e.startMs)} – ${seconds(e.endMs)} " + tr("с"), style = MaterialTheme.typography.labelLarge)
            Text("${seconds(e.duration)} / 60 " + tr("с"), color = scheme.primary)
        }
        Box(Modifier.padding(vertical = 4.dp).height(48.dp).clip(RoundedCornerShape(14.dp))) {
            Row(Modifier.fillMaxSize()) {
                frames.forEach { Image(it, null, Modifier.fillMaxHeight().weight(1f), contentScale = ContentScale.Crop) }
            }
            RangeSlider(value = e.startMs.toFloat()..e.endMs.toFloat(), valueRange = 0f..total.toFloat(),
                onValueChange = { range ->
                    pause()
                    val a = range.start.toLong()
                    val b = range.endInclusive.toLong()
                    val next = if (a != e.startMs) e.trim(a, b, total) else e.trim(maxOf(e.startMs, b-60_000), b, total)
                    history.set(next.copy(coverMs = if (a != e.startMs) next.startMs else next.endMs - 1), "trim")
                }, onValueChangeFinished = history::endGesture, modifier = Modifier.fillMaxSize(),
                colors = SliderDefaults.colors(activeTrackColor = scheme.primary.copy(alpha = .2f),
                    inactiveTrackColor = Color.Black.copy(alpha = .72f)))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Обложка"), style = MaterialTheme.typography.labelLarge)
            Slider(value = e.coverMs.toFloat(), onValueChange = {
                pause()
                history.set(e.copy(coverMs = it.toLong()), "cover")
            }, valueRange = e.startMs.toFloat()..(e.endMs - 1).toFloat(),
                onValueChangeFinished = history::endGesture, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
            Text(seconds(e.coverMs), style = MaterialTheme.typography.labelMedium)
        }
    }
}
