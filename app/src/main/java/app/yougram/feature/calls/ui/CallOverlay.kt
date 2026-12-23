package app.yougram.feature.calls.ui

import app.yougram.core.i18n.tr
import android.Manifest
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import app.yougram.core.ui.component.avatarBaseColor
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.material3.MotionScheme
import app.yougram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.yougram.core.ui.component.FileAvatar
import app.yougram.feature.calls.data.ActiveCall
import app.yougram.feature.calls.data.AudioRoute
import app.yougram.feature.calls.data.CallManager
import app.yougram.feature.calls.data.CallPhase
import app.yougram.feature.calls.data.TgCallsEngine
import app.yougram.feature.chat.data.ChatRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Полноэкранный экран видео/аудио звонка: кнопки с подписями и анимации появления, нажатий и смены состояний. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CallOverlay(manager: CallManager, chats: ChatRepository, onWrite: (Long) -> Unit) {
    val context = LocalContext.current
    val call by manager.call.collectAsState()
    val route by manager.route.collectAsState()

    fun has(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    // Какой ответ выбрал пользователь, пока шёл запрос разрешений («Видео» или «Голос»).
    var pendingVideo by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var pendingCallId by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Int?>(null) }
    val acceptPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        val id = pendingCallId
        pendingCallId = null
        if (id == null || manager.call.value?.id != id) return@rememberLauncherForActivityResult
        if (has(Manifest.permission.RECORD_AUDIO)) {
            // Без разрешения на камеру принимаем звонок без видео, а не роняем его.
            manager.accept(withVideo = pendingVideo && has(Manifest.permission.CAMERA))
        } else {
            Toast.makeText(context, tr("Нужен доступ к микрофону"), Toast.LENGTH_SHORT).show()
        }
    }

    val requestPermissions: (Boolean) -> Unit = { withVideo ->
        // Bluetooth не обязателен: без него звонок идёт через динамик, поэтому его отказ не должен
        // заново открывать системное окно при каждом ответе.
        val required = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (withVideo) add(Manifest.permission.CAMERA)
        }
        if (required.all(::has)) {
            manager.accept(withVideo = withVideo)
        } else {
            pendingCallId = call?.id
            pendingVideo = withVideo
            val ask = required.filterNot(::has) +
                    listOfNotNull(Manifest.permission.BLUETOOTH_CONNECT.takeIf { android.os.Build.VERSION.SDK_INT >= 31 && !has(it) })
            acceptPermissions.launch(ask.toTypedArray())
        }
    }

    val remoteVideoFlow = remember(manager.engine) {
        (manager.engine as? TgCallsEngine)?.remoteVideoActive ?: MutableStateFlow(false)
    }
    val remoteVideo by remoteVideoFlow.collectAsState()
    val frontFlow = remember(manager.engine) {
        (manager.engine as? TgCallsEngine)?.frontCamera ?: MutableStateFlow(true)
    }
    val frontCamera by frontFlow.collectAsState()

    // Последний звонок держим, чтобы экран успел проиграть анимацию закрытия.
    var lastCall by remember { mutableStateOf<ActiveCall?>(null) }
    if (call != null) lastCall = call

    var cameraCallId by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Int?>(null) }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val id = cameraCallId
        cameraCallId = null
        val current = manager.call.value
        if (current != null && current.id == id && current.phase == CallPhase.ACTIVE) {
            if (granted) manager.toggleCamera(true)
            else Toast.makeText(context, tr("Нужен доступ к камере"), Toast.LENGTH_SHORT).show()
        }
    }

    MaterialExpressiveTheme(motionScheme = MotionScheme.expressive()) {
        AnimatedVisibility(
            visible = call != null,
            enter = fadeIn(tween(260)) + slideInVertically(spring(stiffness = Spring.StiffnessMediumLow)) { it / 10 },
            exit = fadeOut(tween(200)) + slideOutVertically(tween(220)) { it / 10 },
        ) {
            val c = lastCall ?: return@AnimatedVisibility
            CallContent(
                c = c,
                manager = manager,
                chats = chats,
                onWrite = {
                    if (manager.call.value?.id == c.id && manager.call.value?.phase == CallPhase.RINGING) {
                        manager.hangUp()
                        onWrite(c.userId)
                    }
                },
                onCamera = {
                    if (c.isVideo || has(Manifest.permission.CAMERA)) manager.toggleCamera(!c.isVideo)
                    else {
                        cameraCallId = c.id
                        cameraPermission.launch(Manifest.permission.CAMERA)
                    }
                },
                route = route,
                remoteVideo = remoteVideo,
                frontCamera = frontCamera,
                onAccept = requestPermissions,
            )
        }
    }
}

@Composable
private fun CallContent(
    c: ActiveCall,
    manager: CallManager,
    chats: ChatRepository,
    onWrite: () -> Unit,
    onCamera: () -> Unit,
    route: AudioRoute,
    remoteVideo: Boolean,
    frontCamera: Boolean,
    onAccept: (Boolean) -> Unit,
) {
    val config = LocalConfiguration.current
    val landscape = config.screenWidthDp > config.screenHeightDp
    val compact = config.screenHeightDp < 640
    val base = avatarBaseColor(c.userId.toString())
    val tone = remember(base) {
        var t = 0.14f
        while (lerp(base, Color.Black, t).luminance() > 0.26f && t < 0.7f) t += 0.06f
        lerp(base, Color.Black, t)
    }
    var elapsed by remember(c.startedAtMillis) { mutableStateOf(0) }
    LaunchedEffect(c.startedAtMillis, c.phase) {
        val start = c.startedAtMillis ?: return@LaunchedEffect
        while (c.phase == CallPhase.ACTIVE) {
            elapsed = ((System.currentTimeMillis() - start) / 1000).toInt()
            delay(500)
        }
    }

    val status = when {
        c.phase == CallPhase.ACTIVE -> "%d:%02d".format(elapsed / 60, elapsed % 60)
        c.phase == CallPhase.RINGING && !c.isOutgoing -> if (c.isVideo) "Входящий видеозвонок" else "Входящий звонок"
        else -> c.message ?: ""
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tone, lerp(tone, Color.Black, 0.38f))))
            .drawBehind {
                drawRect(Brush.radialGradient(
                    listOf(lerp(base, Color.White, 0.4f).copy(alpha = 0.32f), Color.Transparent),
                    center = Offset(size.width / 2f, size.height * 0.3f), radius = size.minDimension * 0.8f,
                ))
            }
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } },
    ) {
        // 1. Удалённый видеопоток. Флаг «собеседник шлёт видео» приходит раньше кадров (а иногда кадры не
        // приходят вовсе), поэтому аватар прячем только после первого реально отрисованного кадра.
        // В видеозвонке поверхность готова заранее: кадры могут прийти раньше флага, а у части версий движка флага нет.
        val wantSurface = c.phase == CallPhase.ACTIVE && (c.isVideo || remoteVideo)
        var remoteFrameShown by remember(c.id) { mutableStateOf(false) }
        LaunchedEffect(wantSurface) { if (!wantSurface) remoteFrameShown = false }
        val showRemote = wantSurface && remoteVideo && remoteFrameShown
        if (wantSurface) {
            VideoSurface(
                videoSinkSetter = { sink -> (manager.engine as? TgCallsEngine)?.remoteVideoSink = sink },
                modifier = Modifier.fillMaxSize(),
                onFirstFrame = { remoteFrameShown = true },
            )
        }

        Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            if (showRemote) {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.4f), Color.Transparent, Color.Black.copy(alpha = 0.6f)),
                )))
            }
            if (!showRemote) {
                Column(
                    Modifier.align(if (landscape) Alignment.CenterStart else Alignment.TopCenter)
                        .fillMaxWidth(if (landscape) 0.46f else 1f)
                        .padding(top = if (compact) 8.dp else 72.dp, start = 16.dp, end = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CallAvatar(c, chats, compact)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        c.title.ifEmpty { tr("Звонок") }, color = Color.White,
                        fontSize = if (compact) 24.sp else 32.sp, fontWeight = FontWeight.ExtraBold,
                        maxLines = if (compact) 1 else 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        status, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
            if (c.emojis.isNotEmpty() && c.phase == CallPhase.ACTIVE) {
                var expanded by remember(c.id) { mutableStateOf(false) }
                Column(
                    Modifier.align(if (landscape) Alignment.TopCenter else Alignment.TopStart)
                        .padding(12.dp).clip(RoundedCornerShape(22.dp))
                        .background(Color.Black.copy(alpha = 0.3f)).clickable { expanded = !expanded }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(c.emojis.joinToString(" "), fontSize = if (expanded) 24.sp else 18.sp)
                    if (showRemote) Text(status, color = Color.White, fontSize = 14.sp)
                    if (expanded) Text("Сверьте эмодзи с собеседником", color = Color.White, fontSize = 12.sp)
                }
            }

            // 3. Своё видео: плавно появляется, перетаскивается и пружинно возвращается в угол.
            AnimatedVisibility(
                visible = c.isVideo && c.phase == CallPhase.ACTIVE,
                enter = fadeIn(tween(250)) + scaleIn(initialScale = 0.8f, animationSpec = tween(250)),
                exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.8f, animationSpec = tween(150)),
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                val scope = rememberCoroutineScope()
                val offsetX = remember { Animatable(0f) }
                val offsetY = remember { Animatable(0f) }
                Box(
                    modifier = Modifier
                        .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                        .padding(16.dp)
                        .size(if (landscape) 150.dp else 108.dp, if (landscape) 100.dp else 162.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(28.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = {
                                    scope.launch { offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessLow)) }
                                    scope.launch { offsetY.animateTo(0f, spring(stiffness = Spring.StiffnessLow)) }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    scope.launch {
                                        offsetX.snapTo(offsetX.value + dragAmount.x)
                                        offsetY.snapTo(offsetY.value + dragAmount.y)
                                    }
                                },
                            )
                        },
                ) {
                    VideoSurface(
                        videoSinkSetter = { sink -> (manager.engine as? TgCallsEngine)?.localVideoSink = sink },
                        isOverlay = true,
                        mirror = frontCamera,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            if (c.phase != CallPhase.ENDED) {
                CallControls(
                    c, route, manager.engine.supportsVideo, onWrite, onAccept, onCamera,
                    onHangUp = { manager.hangUp() }, onMute = { manager.setMuted(!c.muted) },
                    onRoute = manager::cycleRoute, onSwitch = manager::switchCamera,
                    modifier = Modifier.align(if (landscape) Alignment.BottomEnd else Alignment.BottomCenter)
                        .fillMaxWidth(if (landscape && !showRemote) 0.54f else 1f)
                        .padding(horizontal = 12.dp, vertical = if (compact) 12.dp else 36.dp),
                )
            }
        }
    }
}

@Composable
internal fun CallControls(
    c: ActiveCall, route: AudioRoute, supportsVideo: Boolean,
    onWrite: () -> Unit, onAccept: (Boolean) -> Unit, onCamera: () -> Unit,
    onHangUp: () -> Unit, onMute: () -> Unit, onRoute: () -> Unit, onSwitch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val incoming = !c.isOutgoing && c.phase == CallPhase.RINGING
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (incoming) {
            Text("Отклонить и написать", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.14f))
                    .clickable(onClick = onWrite).padding(horizontal = 16.dp, vertical = 12.dp))
            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                CallActionButton(Icons.Filled.CallEnd, "Отклонить", color = CallRed, side = 76.dp, onClick = onHangUp)
                val video = c.isVideo && supportsVideo
                if (video) {
                    CallActionButton(Icons.Filled.Call, "Голос", color = Color.White.copy(alpha = 0.2f), side = 76.dp) { onAccept(false) }
                }
                CallActionButton(if (video) Icons.Filled.Videocam else Icons.Filled.Call, "Ответить",
                    color = CallGreen, side = 76.dp) { onAccept(video) }
            }
        } else {
            val active = c.phase == CallPhase.ACTIVE
            val dense = LocalConfiguration.current.screenWidthDp < 380 || LocalConfiguration.current.screenHeightDp < 500
            val side = if (dense) 48.dp else 62.dp
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                val cell = Modifier.weight(1f)
                if (active) {
                    CallActionButton(if (c.muted) Icons.Filled.MicOff else Icons.Filled.Mic, "Микрофон",
                        cell, active = c.muted, side = side, showLabel = !dense, onClick = onMute)
                    if (supportsVideo) {
                        CallActionButton(if (c.isVideo) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                            "Камера", cell, active = c.isVideo, side = side, showLabel = !dense, onClick = onCamera)
                    }
                    val (icon, label) = when (route) {
                        AudioRoute.SPEAKER -> Icons.AutoMirrored.Filled.VolumeUp to "Динамик"
                        AudioRoute.BLUETOOTH -> Icons.Filled.Bluetooth to "Bluetooth"
                        AudioRoute.EARPIECE -> Icons.Filled.PhoneInTalk to "Телефон"
                    }
                    CallActionButton(icon, label, cell, active = route != AudioRoute.EARPIECE,
                        side = side, showLabel = !dense, onClick = onRoute)
                    if (c.isVideo) CallActionButton(Icons.Filled.Cameraswitch, "Поворот", cell,
                        side = side, showLabel = !dense, onClick = onSwitch)
                }
                CallActionButton(Icons.Filled.CallEnd, "Завершить", cell, color = CallRed,
                    side = if (active) side else 76.dp, showLabel = !dense || !active, onClick = onHangUp)
            }
        }
    }
}

@Composable
private fun CallAvatar(c: ActiveCall, chats: ChatRepository, compact: Boolean) {
    val sun = MaterialShapes.Sunny.toShape()
    val side = if (compact) 144.dp else 280.dp
    Box(Modifier.size(side), contentAlignment = Alignment.Center) {
        if (c.phase == CallPhase.RINGING && !app.yougram.core.ui.rememberReduceMotion()) {
            val waves = rememberInfiniteTransition(label = "ring")
            val pulse by waves.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "pulse")
            repeat(2) { index ->
                Box(Modifier.size(side * 0.75f).graphicsLayer {
                    val p = (pulse + index * 0.5f) % 1f
                    scaleX = 1f + p * 0.4f
                    scaleY = scaleX
                    rotationZ = p * 36f
                    alpha = (1f - p) * 0.28f
                }.clip(sun).background(Color.White))
            }
        }
        Box(Modifier.size(side * (232f / 280f)).clip(sun).background(Color.White.copy(alpha = 0.16f)))
        FileAvatar(
            title = c.title, fileId = c.avatarFileId, fileState = chats::fileState,
            size = side * 0.6f, shape = MaterialShapes.Cookie9Sided.toShape(),
        )
    }
}
