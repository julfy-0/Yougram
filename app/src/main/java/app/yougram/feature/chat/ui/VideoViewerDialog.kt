package app.yougram.feature.chat.ui

import android.graphics.Bitmap
import android.net.Uri
import android.view.TextureView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import app.yougram.core.i18n.tr
import app.yougram.core.ui.DeviceTier
import app.yougram.core.ui.SecureWindowEffect
import app.yougram.core.ui.glass.BackdropState
import app.yougram.core.ui.glass.LocalGlass
import app.yougram.core.ui.glass.backdropSource
import app.yougram.core.ui.glass.glass
import app.yougram.core.settings.GlassSettings
import app.yougram.core.ui.glass.rememberBackdropState
import app.yougram.core.ui.rememberDeviceTier
import app.yougram.core.ui.theme.ensureContrast
import app.yougram.core.ui.theme.sampleImageTint
import app.yougram.navbar.liquidGlass
import app.yougram.navbar.liquidGlassSupported
import app.yougram.core.ui.component.LoadingIndicator
import java.io.File
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val playerSpeeds = listOf(.5f, 1f, 1.25f, 1.5f, 2f)

// The centre of the video toggles zoom. Only the two outer zones seek.
internal fun videoSeekSeconds(x: Float, width: Int): Int = when {
    x <= width * .30f -> -10
    x >= width * .70f -> 10
    else -> 0
}

@Composable
fun VideoViewerDialog(
    path: String,
    onDismiss: () -> Unit,
    onError: () -> Unit = onDismiss,
    onSave: (() -> Unit)? = null,
) = key(path) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val exo = remember { ExoPlayer.Builder(context.applicationContext).build() }
    val motion = rememberViewerMotion()
    val poster = rememberVideoPoster(path)
    // Reuse the background thumbnail. Never read pixels from the playing TextureView.
    val thumbnail = remember(poster) {
        poster?.let { Bitmap.createScaledBitmap(it.asAndroidBitmap(), 3, 3, true) }
    }
    val primary = MaterialTheme.colorScheme.primary
    val palette = remember(thumbnail, primary) {
        val tint = thumbnail?.let { bitmap ->
            val pixels = IntArray(9)
            bitmap.getPixels(pixels, 0, 3, 0, 0, 3, 3)
            sampleImageTint(pixels)
        }
        videoPalette(tint, primary)
    }
    var ratio by remember { mutableFloatStateOf(0f) }
    val aspect = if (ratio > 0) ratio else poster?.let { it.width.toFloat() / it.height } ?: (16f / 9f)
    val aspectNow by rememberUpdatedState(aspect)
    val fail by rememberUpdatedState(onError)
    var buffering by remember { mutableStateOf(true) }
    var shown by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(true) }
    var muted by remember { mutableStateOf(false) }
    var chrome by remember { mutableStateOf(true) }
    var position by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }
    var seekHint by remember { mutableIntStateOf(0) }
    var fast by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1f) }
    var scrub by remember { mutableStateOf<Float?>(null) }
    var touches by remember { mutableIntStateOf(0) }
    val shownAlpha by animateFloatAsState(if (shown) 1f else 0f, tween(160), label = "video-shown")
    val owner = LocalLifecycleOwner.current
    DisposableEffect(exo) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    ratio = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                }
            }

            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == Player.STATE_BUFFERING || state == Player.STATE_IDLE
                if (state == Player.STATE_READY && exo.duration > 0) total = exo.duration.toInt()
                if (state == Player.STATE_ENDED) {
                    playing = false
                    position = total
                    chrome = true
                }
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                playing = playWhenReady && exo.playbackState != Player.STATE_ENDED
            }

            override fun onRenderedFirstFrame() { shown = true }
            override fun onPlayerError(error: PlaybackException) { fail() }
        }
        exo.addListener(listener)
        exo.setMediaItem(MediaItem.fromUri(Uri.fromFile(File(path))))
        exo.playWhenReady = true
        exo.prepare()
        onDispose {
            exo.removeListener(listener)
            exo.release()
        }
    }
    DisposableEffect(owner, exo) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                exo.pause()
                fast = false
                chrome = true
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(buffering) {
        slow = false
        if (buffering) { delay(600); slow = true }
    }
    LaunchedEffect(chrome, playing, touches, scrub != null) {
        if (chrome && playing && scrub == null) { delay(3000); chrome = false }
    }
    LaunchedEffect(speed, fast) { exo.setPlaybackSpeed(if (fast) 2f else speed) }
    LaunchedEffect(seekHint) {
        if (seekHint != 0) { delay(650); seekHint = 0 }
    }
    LaunchedEffect(exo, playing, chrome) {
        while (playing && chrome) {
            if (scrub == null) position = exo.currentPosition.coerceAtLeast(0L).toInt()
            delay(100)
        }
    }

    fun seekBy(delta: Int) {
        if (total <= 0) return
        val to = (exo.currentPosition + delta).coerceIn(0L, total.toLong())
        exo.seekTo(to)
        position = to.toInt()
        touches++
    }

    Dialog(onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        SecureWindowEffect()
        val view = LocalView.current
        DisposableEffect(view, playing) {
            val previous = view.keepScreenOn
            view.keepScreenOn = playing
            onDispose { view.keepScreenOn = previous }
        }
        val visibility = remember { MutableTransitionState(true) }
        visibility.targetState = chrome && !motion.moving
        // Размытие под кнопками есть всегда, кроме слабого железа: жидкое стекло, если включено, иначе обычное размытие.
        val useGlass = rememberDeviceTier() != DeviceTier.Low
        // Capture the video only for visible glass controls, excluding the controls themselves.
        val backdrop = if (useGlass) rememberBackdropState() else null
        val source = if (backdrop != null && (visibility.currentState || visibility.targetState)) {
            Modifier.backdropSource(backdrop)
        } else Modifier
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            VideoBackground(thumbnail, motion)
            Box(
                Modifier.fillMaxSize().then(source).then(motion.input(aspect, onDismiss))
                    .pointerInput(exo) {
                        var held = false
                        detectTapGestures(
                            onPress = { at ->
                                held = false
                                coroutineScope {
                                    val hold = launch {
                                        delay(400)
                                        if (at.x < size.width / 2f && playing && !motion.zoomed && !motion.moving) {
                                            held = true
                                            fast = true
                                        }
                                    }
                                    try { tryAwaitRelease() } finally { hold.cancel(); fast = false }
                                }
                            },
                            onTap = { if (!held) chrome = !chrome; touches++ },
                            onDoubleTap = { at ->
                                val step = videoSeekSeconds(at.x, size.width)
                                if (step == 0) motion.doubleTap(at, size, aspectNow, 2.6f)
                                else if (total > 0) {
                                    seekBy(step * 1000)
                                    seekHint = if (step * seekHint > 0) seekHint + step else step
                                }
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.aspectRatio(aspect).then(motion.layer())) {
                    if (poster != null && shownAlpha < 1f) {
                        Image(poster, null, Modifier.fillMaxSize().graphicsLayer { alpha = 1f - shownAlpha },
                            contentScale = ContentScale.Fit)
                    }
                    AndroidView(
                        factory = { ctx -> TextureView(ctx).also { exo.setVideoTextureView(it) } },
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = shownAlpha },
                    )
                }
                if (slow) LoadingIndicator(Modifier.size(40.dp), color = Color.White)
            }

            if (seekHint != 0) {
                val forward = seekHint > 0
                val sec = kotlin.math.abs(seekHint)
                Box(
                    Modifier
                        .align(if (forward) Alignment.CenterEnd else Alignment.CenterStart)
                        .padding(horizontal = 40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    Text(
                        (if (forward) "+" else "−") + "$sec " + tr("с"),
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (fast) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 64.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text("×2", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }

            val chromeIn = tween<Float>(200, easing = FastOutSlowInEasing)
            val chromeMove = tween<IntOffset>(200, easing = FastOutSlowInEasing)
            val shift = with(density) { 24.dp.roundToPx() }
            AnimatedVisibility(
                visibleState = visibility,
                enter = EnterTransition.None,
                exit = ExitTransition.None,
            ) {
                Box(Modifier.fillMaxSize()) {
                    // Keep the timestamps readable without darkening the whole frame.
                    Box(
                        Modifier.matchParentSize()
                            .animateEnterExit(enter = fadeIn(chromeIn), exit = fadeOut(chromeIn))
                            .background(remember {
                                Brush.verticalGradient(.72f to Color.Transparent, 1f to Color.Black.copy(alpha = .62f))
                            }),
                    )
                    Row(
                        Modifier
                            .align(Alignment.TopCenter)
                            .animateEnterExit(
                                enter = slideInVertically(chromeMove) { -shift } + fadeIn(chromeIn),
                                exit = slideOutVertically(chromeMove) { -shift } + fadeOut(chromeIn),
                            )
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VideoTopButton(palette, Icons.AutoMirrored.Rounded.ArrowBack, tr("Назад"), onClick = onDismiss)
                        Spacer(Modifier.weight(1f))
                        VideoTopControl(
                            palette,
                            stretch = true,
                            onClick = {
                                val steps = playerSpeeds
                                speed = steps[(steps.indexOfFirst { it == speed } + 1).mod(steps.size)]
                                touches++
                            },
                        ) {
                            Text(
                                (if (speed == speed.toInt().toFloat()) speed.toInt().toString() else speed.toString()) + "×",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        VideoTopButton(palette, if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, tr("Звук"), onClick = {
                            muted = !muted
                            exo.volume = if (muted) 0f else 1f
                            touches++
                        })
                        if (onSave != null) {
                            Spacer(Modifier.width(8.dp))
                            VideoTopButton(palette, Icons.Rounded.ArrowDownward, tr("Сохранить"), onClick = { touches++; onSave() })
                        }
                    }

                    Row(
                        Modifier
                            .align(Alignment.Center)
                            .animateEnterExit(enter = fadeIn(chromeIn), exit = fadeOut(chromeIn)),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VideoControl(backdrop, palette, onClick = { seekBy(-10_000) }) {
                            Icon(Icons.Rounded.Replay10, tr("Назад на 10 секунд"), Modifier.size(28.dp), tint = Color.White)
                        }
                        VideoControl(backdrop, palette, main = true, onClick = {
                            if (playing) {
                                exo.pause()
                                playing = false
                            } else {
                                if (exo.playbackState == Player.STATE_ENDED) exo.seekTo(0)
                                exo.play()
                                playing = true
                            }
                        }) {
                            Icon(
                                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                if (playing) tr("Пауза") else tr("Воспроизвести"),
                                Modifier.size(34.dp),
                                tint = palette.ink,
                            )
                        }
                        VideoControl(backdrop, palette, onClick = { seekBy(10_000) }) {
                            Icon(Icons.Rounded.Forward10, tr("Вперёд на 10 секунд"), Modifier.size(28.dp), tint = Color.White)
                        }
                    }

                    Column(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .animateEnterExit(
                                enter = slideInVertically(chromeMove) { shift } + fadeIn(chromeIn),
                                exit = slideOutVertically(chromeMove) { shift } + fadeOut(chromeIn),
                            )
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 18.dp)
                            .padding(bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val done = scrub ?: if (total > 0) position.toFloat() / total else 0f
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(clock(if (scrub != null) (done * total).toInt() else position), color = Color.White, fontSize = 12.sp)
                            Text(clock(total), color = Color.White, fontSize = 12.sp)
                        }
                        androidx.compose.material3.Slider(
                            value = done.coerceIn(0f, 1f),
                            onValueChange = { v -> if (total > 0) { scrub = v; touches++ } },
                            onValueChangeFinished = {
                                scrub?.let { at ->
                                    exo.seekTo((at * total).toLong())
                                    position = (at * total).toInt()
                                }
                                scrub = null
                                touches++
                            },
                            enabled = total > 0,
                            colors = androidx.compose.material3.SliderDefaults.colors(
                                thumbColor = palette.accent,
                                activeTrackColor = palette.accent,
                                inactiveTrackColor = palette.accent.copy(alpha = .30f),
                                disabledThumbColor = Color.White.copy(alpha = 0.5f),
                                disabledActiveTrackColor = Color.White.copy(alpha = 0.5f),
                                disabledInactiveTrackColor = Color.White.copy(alpha = 0.2f),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(2.dp))
                    }
                }
            }
        }
    }
}

internal data class VideoPalette(val accent: Color, val container: Color, val ink: Color)

internal fun videoPalette(sample: Color?, fallback: Color): VideoPalette {
    // Neutral frames have no reliable hue. Keep the theme hue for those videos.
    val seed = sample?.takeIf {
        maxOf(it.red, it.green, it.blue) - minOf(it.red, it.green, it.blue) > .055f
    } ?: fallback
    val peak = maxOf(seed.red, seed.green, seed.blue).coerceAtLeast(.01f)
    val hue = Color(seed.red / peak, seed.green / peak, seed.blue / peak)
    val ink = lerp(hue, Color.Black, .78f)
    val accent = ensureContrast(lerp(hue, Color.White, .23f), ink, 7f)
    val container = ensureContrast(lerp(hue, Color.Black, .45f), Color.White, 5f)
    return VideoPalette(accent, container, ink)
}

@Composable
private fun VideoBackground(thumbnail: Bitmap?, motion: ViewerMotion) {
    val colors = remember(thumbnail) { thumbnail?.asImageBitmap() }
    val base = lerp(MaterialTheme.colorScheme.surfaceContainerHigh, Color(0xFF202330), .7f)
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - motion.away(this) * .9f }.background(base)) {
        if (colors != null) {
            Image(colors, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, alpha = .46f)
        }
    }
}

@Composable
private fun VideoControl(
    backdrop: BackdropState?,
    palette: VideoPalette,
    main: Boolean = false,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 1.06f else 1f, spring(.62f, 340f), label = "video-scale")
    val fade by animateFloatAsState(if (pressed) .82f else 1f, spring(.8f, 300f), label = "video-fade")
    val shape = if (main) RoundedCornerShape(24.dp) else CircleShape
    val tint = if (main) palette.accent else palette.ink
    val liquid = LocalGlass.current.liquid && liquidGlassSupported
    val surface = when {
        backdrop == null -> Modifier.background(tint.copy(alpha = if (main) 1f else .72f), shape)
        liquid -> Modifier.liquidGlass(
            source = backdrop.layer,
            sourceOffset = { backdrop.sourceOffset },
            shape = shape,
            tint = tint,
            tintAlpha = if (main) .9f else .62f,
            blurDp = 18f,
        )
        else -> Modifier.glass(
            backdrop,
            GlassSettings(blurRadius = 24f, opacity = if (main) .78f else .42f),
            shape,
            tint = tint,
        )
    }
    Box(
        Modifier.size(if (main) 74.dp else 52.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = fade }
            .then(surface).clip(shape)
            .clickable(interactionSource = interactions, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun VideoTopControl(palette: VideoPalette, stretch: Boolean = false, onClick: () -> Unit, content: @Composable () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val radius by animateDpAsState(if (pressed) 14.dp * .62f else 14.dp, spring(.7f, 500f), label = "video-corner")
    val scale by animateFloatAsState(if (pressed) 1.05f else 1f, spring(.62f, 340f), label = "video-grow")
    Box(
        (if (stretch) Modifier.height(44.dp).widthIn(min = 44.dp) else Modifier.size(44.dp))
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(radius)).background(palette.container)
            .clickable(interactionSource = interactions, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun VideoTopButton(palette: VideoPalette, icon: ImageVector, description: String, onClick: () -> Unit) {
    VideoTopControl(palette, onClick = onClick) {
        Icon(icon, description, Modifier.size(24.dp), tint = Color.White)
    }
}

private fun clock(ms: Int): String {
    val all = (ms / 1000).coerceAtLeast(0)
    return if (all >= 3600) "%d:%02d:%02d".format(all / 3600, all / 60 % 60, all % 60)
    else "%d:%02d".format(all / 60, all % 60)
}
