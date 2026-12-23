package app.yougram.feature.calls.ui

import app.yougram.core.ui.theme.selectionChipColors
import app.yougram.feature.settings.component.CheckSwitch
import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import app.yougram.YougramApp
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.StopScreenShare
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import app.yougram.feature.calls.data.GroupCallEngine
import app.yougram.feature.calls.data.GroupVideoSource
import app.yougram.feature.calls.data.RtmpInfo
import org.webrtc.VideoSink
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import app.yougram.core.ui.component.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import org.webrtc.RendererCommon
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.feature.calls.data.GroupCallRepository
import app.yougram.feature.calls.data.JoinAsOption
import app.yougram.feature.calls.data.VoiceChatParticipant
import app.yougram.feature.calls.data.VoiceChatInfo
import app.yougram.feature.chat.data.SendSchedule
import app.yougram.feature.chat.ui.ScheduleSendDialog
import kotlinx.coroutines.launch
import java.util.Date

/**
 * Голосовой чат группы или канала: состояние, участники, запуск, расписание, завершение,
 * подключение к звуку (микрофон при входе выключен) и выход.
 */
@Composable
fun VoiceChatDialog(repository: GroupCallRepository, chatId: Long, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val engine = remember { (context.applicationContext as YougramApp).container.groupCallEngine }
    val session by engine.state.collectAsState()
    var pendingJoin by remember { mutableStateOf<VoiceChatInfo?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<VoiceChatInfo?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var title by remember { mutableStateOf("") }
    var scheduling by remember { mutableStateOf(false) }
    var joinAs by remember { mutableStateOf<List<JoinAsOption>>(emptyList()) }
    var selected by remember { mutableStateOf<VoiceChatParticipant?>(null) }
    /** Закреплённый видеопоток (endpointId): показывается крупно; null — первый из доступных. */
    var pinned by remember { mutableStateOf<String?>(null) }
    var fullscreen by remember { mutableStateOf(false) }
    var rtmp by remember { mutableStateOf<RtmpInfo?>(null) }

    LaunchedEffect(reload) {
        try {
            info = repository.info(chatId)
            error = null
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message
        }
        loaded = true
    }

    // «Войти от имени»: варианты нужны, только пока мы ещё не в чате.
    LaunchedEffect(info?.groupCallId, session == null) {
        joinAs = if (info?.isActive == true && session == null) {
            runCatching { repository.joinAsOptions(chatId) }.getOrDefault(emptyList())
        } else emptyList()
    }

    // Пока мы в чате, список участников обновляем раз в несколько секунд.
    LaunchedEffect(session?.groupCallId) {
        while (session != null) {
            delay(5_000)
            reload++
        }
    }

    fun run(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                block()
                error = null
                reload++
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: tr("Не удалось выполнить действие")
            }
            busy = false
        }
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val target = pendingJoin
        pendingJoin = null
        if (granted && target != null) run { engine.join(chatId, target.groupCallId) }
        else if (!granted) error = tr("Нужен доступ к микрофону, чтобы войти в голосовой чат")
    }
    fun join(target: VoiceChatInfo) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            run { engine.join(chatId, target.groupCallId) }
        } else {
            pendingJoin = target
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) run { engine.setCameraEnabled(true) } else error = tr("Нужен доступ к камере, чтобы включить видео")
    }
    fun toggleCamera(on: Boolean) {
        if (!on) {
            run { engine.setCameraEnabled(false) }
        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            run { engine.setCameraEnabled(true) }
        } else {
            cameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    // Демонстрация экрана: системный запрос разрешения; сам захват и служба запускаются в движке после согласия.
    val screenPermission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) run { engine.startScreenSharing(data) }
        else error = tr("Доступ к экрану не разрешён")
    }
    fun toggleScreen(on: Boolean) {
        if (!on) {
            run { engine.stopScreenSharing() }
        } else {
            val manager = context.getSystemService(MediaProjectionManager::class.java)
            if (manager == null) error = tr("Демонстрация экрана недоступна на этом устройстве")
            else screenPermission.launch(manager.createScreenCaptureIntent())
        }
    }

    if (scheduling) {
        ScheduleSendDialog(
            canWhenOnline = false,
            onDismiss = { scheduling = false },
            onConfirm = { s ->
                scheduling = false
                if (s is SendSchedule.At) run { repository.create(chatId, title.trim(), s.epochSeconds) }
            },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Голосовой чат") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val current = info
                when {
                    !loaded -> Text("Загрузка…")
                    current == null -> {
                        Text("В этом чате пока нет голосового чата. Начать его могут администраторы.")
                        OutlinedTextField(
                            value = title, onValueChange = { title = it.take(64) },
                            label = { Text("Название (необязательно)") }, singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TextButton(enabled = !busy, onClick = { run { repository.create(chatId, title.trim(), rtmp = true) } }) {
                            Text("Начать эфир (RTMP)")
                        }
                    }
                    else -> {
                        Text(
                            current.title.ifBlank { tr("Голосовой чат") },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        val status = when {
                            current.scheduledStart != 0 && !current.isActive ->
                                tr("Запланирован на {0}", DateFormat.format("d MMM, HH:mm", Date(current.scheduledStart * 1000L)).toString())
                            current.isActive -> tr("Идёт · участников: {0}", current.participantCount)
                            else -> tr("Завершён")
                        }
                        Text(status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (current.scheduledStart != 0 && !current.isActive) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Напомнить о начале", Modifier.weight(1f))
                                CheckSwitch(
                                    checked = current.remindMe,
                                    onCheckedChange = { on -> run { repository.setReminder(current.groupCallId, on) } },
                                )
                            }
                        }
                        val live = session?.takeIf { it.groupCallId == current.groupCallId }
                        val videos = live?.videos.orEmpty()
                        val main = videos.firstOrNull { it.endpointId == pinned } ?: videos.firstOrNull()
                        fun whoOf(v: GroupVideoSource) = current.participants.firstOrNull { it.key == v.participantKey }?.name.orEmpty()
                        if (main != null && !fullscreen) {
                            key(main.endpointId) {
                                VideoTile(engine, main, whoOf(main), 200.dp, Modifier.fillMaxWidth()) {
                                    IconButton(onClick = { fullscreen = true }, Modifier.align(Alignment.TopEnd)) {
                                        Icon(Icons.Filled.Fullscreen, tr("На весь экран"), tint = Color.White)
                                    }
                                }
                            }
                        }
                        if (videos.size > 1) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                videos.forEach { v ->
                                    FilterChip(
                                        colors = selectionChipColors(),
                                        selected = v.endpointId == main?.endpointId,
                                        onClick = { pinned = v.endpointId },
                                        label = { Text(whoOf(v).ifBlank { tr("Эфир") } + if (v.isScreen) tr(" · экран") else "") },
                                    )
                                }
                            }
                        }
                        if (live?.cameraOn == true) {
                            Box(Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black)) {
                                VideoSurface(
                                    videoSinkSetter = { sink -> engine.attachLocal(sink) },
                                    modifier = Modifier.fillMaxWidth().height(120.dp),
                                    isOverlay = true,
                                    mirror = live.frontCamera,
                                    scalingType = RendererCommon.ScalingType.SCALE_ASPECT_FIT,
                                )
                                Text(
                                    tr("Вы"), Modifier.align(Alignment.BottomStart).padding(8.dp), color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                        if (current.participants.isNotEmpty()) {
                            LazyColumn(Modifier.heightIn(max = 240.dp)) {
                                items(current.participants, key = { it.key }) { p ->
                                    Row(
                                        Modifier.fillMaxWidth()
                                            .clickable(enabled = session != null && session?.streaming != true && !p.isMe) { selected = p }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            if (p.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic, null,
                                            tint = if (p.isSpeaking || session?.speaking?.contains(p.ssrc) == true && p.ssrc != 0 || p.isMe && session?.speaking?.contains(0) == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            (p.name.ifBlank { tr("Участник") }) + if (p.isMe) tr(" (вы)") else "",
                                            Modifier.weight(1f),
                                        )
                                        if (p.hasScreen) Icon(Icons.Filled.ScreenShare, tr("Экран"))
                                        if (p.hasVideo) Icon(Icons.Filled.Videocam, tr("Видео"))
                                        if (p.handRaised) Icon(Icons.Filled.PanTool, null)
                                    }
                                }
                            }
                        }
                        val mine = session?.takeIf { it.groupCallId == current.groupCallId }
                        if (mine == null && joinAs.size > 1) {
                            Text("Войти как", style = MaterialTheme.typography.labelLarge)
                            joinAs.forEach { o ->
                                Row(
                                    Modifier.fillMaxWidth().clickable {
                                        run {
                                            repository.setJoinAs(chatId, o.key)
                                            joinAs = joinAs.map { it.copy(isDefault = it.key == o.key) }
                                        }
                                    },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(selected = o.isDefault, onClick = null)
                                    Text(o.name, Modifier.padding(start = 8.dp))
                                }
                            }
                        }
                        if (mine != null && mine.muted && !mine.streaming) {
                            TextButton(enabled = !busy, onClick = { run { engine.setHandRaised(!mine.handRaised) } }) {
                                Icon(Icons.Filled.PanTool, null)
                                Text(if (mine.handRaised) "Опустить руку" else "Поднять руку")
                            }
                        }
                        if (mine != null && !mine.streaming) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(enabled = !busy, onClick = { toggleCamera(!mine.cameraOn) }) {
                                    Icon(if (mine.cameraOn) Icons.Filled.VideocamOff else Icons.Filled.Videocam, null)
                                    Text(if (mine.cameraOn) "Выключить камеру" else "Включить камеру")
                                }
                                if (mine.cameraOn) {
                                    TextButton(onClick = { engine.switchCamera() }) {
                                        Icon(Icons.Filled.FlipCameraAndroid, null)
                                        Text("Сменить")
                                    }
                                }
                            }
                            TextButton(enabled = !busy, onClick = { toggleScreen(!mine.screenOn) }) {
                                Icon(if (mine.screenOn) Icons.Filled.StopScreenShare else Icons.Filled.ScreenShare, null)
                                Text(if (mine.screenOn) "Остановить показ экрана" else "Показать экран")
                            }
                        }
                        if (current.isRtmp && current.canManage) {
                            TextButton(enabled = !busy, onClick = { run { rtmp = repository.rtmpInfo(chatId) } }) { Text("Данные для трансляции") }
                        }
                        when {
                            mine != null -> Text(
                                when {
                                    mine.streaming -> tr("Идёт эфир")
                                    mine.reconnecting && !mine.connected -> tr("Нет сети, переподключаемся…")
                                    mine.connected -> tr("Вы подключены")
                                    else -> tr("Подключение…")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            current.isRtmp -> Text(
                                "Это трансляция: можно смотреть и слушать эфир.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        mine?.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            val current = info
            val mine = session?.takeIf { it.groupCallId == current?.groupCallId }
            when {
                !loaded -> Unit
                mine != null -> Row {
                    if (!mine.streaming) {
                        TextButton(enabled = !busy, onClick = { run { engine.setMuted(!mine.muted) } }) {
                            Icon(if (mine.muted) Icons.Filled.MicOff else Icons.Filled.Mic, null)
                            Text(if (mine.muted) "Включить микрофон" else "Выключить микрофон")
                        }
                    }
                    TextButton(enabled = !busy, onClick = { run { engine.leave() } }) {
                        Text(if (mine.streaming) "Остановить" else "Выйти")
                    }
                }
                current != null && current.isActive && current.isRtmp && session == null ->
                    Row {
                        if (current.canManage) {
                            TextButton(enabled = !busy, onClick = { run { repository.end(current.groupCallId) } }) { Text("Завершить") }
                        }
                        TextButton(enabled = !busy, onClick = { run { engine.watchStream(chatId, current.groupCallId) } }) { Text("Смотреть эфир") }
                    }
                current != null && current.isActive && !current.isRtmp && session == null ->
                    Row {
                        if (current.canManage) {
                            TextButton(enabled = !busy, onClick = { run { repository.end(current.groupCallId) } }) { Text("Завершить") }
                        }
                        TextButton(enabled = !busy, onClick = { join(current) }) { Text("Присоединиться") }
                    }
                current == null -> Row {
                    TextButton(enabled = !busy, onClick = { scheduling = true }) { Text("Запланировать") }
                    TextButton(enabled = !busy, onClick = { run { repository.create(chatId, title.trim()) } }) { Text("Начать") }
                }
                current.canManage && current.scheduledStart != 0 && !current.isActive ->
                    TextButton(enabled = !busy, onClick = { run { repository.startScheduled(current.groupCallId) } }) { Text("Начать сейчас") }
                current.canManage && current.isActive ->
                    TextButton(enabled = !busy, onClick = { run { repository.end(current.groupCallId) } }) { Text("Завершить") }
                else -> Unit
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } },
    )

    if (fullscreen) {
        val feed = session?.videos.orEmpty().let { list -> list.firstOrNull { it.endpointId == pinned } ?: list.firstOrNull() }
        if (feed == null) {
            fullscreen = false
        } else {
            Dialog(
                onDismissRequest = { fullscreen = false },
                properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
            ) {
                key(feed.endpointId) {
                    VideoTile(
                        engine, feed,
                        info?.participants?.firstOrNull { it.key == feed.participantKey }?.name.orEmpty(),
                        null, Modifier.fillMaxSize(), square = true,
                    ) {
                        IconButton(onClick = { fullscreen = false }, Modifier.align(Alignment.TopEnd).padding(top = 24.dp)) {
                            Icon(Icons.Filled.FullscreenExit, tr("Свернуть"), tint = Color.White)
                        }
                    }
                }
            }
        }
    }

    rtmp?.let { r ->
        val clipboard = LocalClipboardManager.current
        AlertDialog(
            onDismissRequest = { rtmp = null },
            title = { Text("Данные для трансляции") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Адрес сервера", style = MaterialTheme.typography.labelLarge)
                    Text(r.url, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { clipboard.setText(AnnotatedString(r.url)) }) { Text("Копировать адрес") }
                    Text("Ключ потока", style = MaterialTheme.typography.labelLarge)
                    Text(r.streamKey, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { clipboard.setText(AnnotatedString(r.streamKey)) }) { Text("Копировать ключ") }
                    Text(
                        "Укажите их в программе для трансляции (например, OBS). Не показывайте ключ другим.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(enabled = !busy, onClick = { run { rtmp = repository.replaceRtmpKey(chatId) } }) { Text("Новый ключ") }
            },
            dismissButton = { TextButton(onClick = { rtmp = null }) { Text("Закрыть") } },
        )
    }

    selected?.let { p ->
        val volume = session?.volumes?.get(p.ssrc) ?: 100
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(p.name.ifBlank { tr("Участник") }) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (p.ssrc != 0) {
                        Text(tr("Громкость у вас: {0}%", volume), style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = volume.toFloat(),
                            onValueChange = { engine.setParticipantVolume(p.ssrc, it.toInt()) },
                            valueRange = 0f..200f,
                        )
                        if (volume == 0) {
                            TextButton(onClick = { engine.setParticipantVolume(p.ssrc, 100) }) { Text("Вернуть звук") }
                        }
                        Text(
                            "Громкость меняется только у вас, остальные слышат как раньше.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text("Звук этого участника ещё не подключён, громкость недоступна.")
                    }
                }
            },
            confirmButton = {
                val feeds = session?.videos.orEmpty().filter { it.participantKey == p.key }
                if (feeds.isNotEmpty()) {
                    TextButton(onClick = {
                        pinned = feeds.first().endpointId
                        selected = null
                    }) { Text("Смотреть видео") }
                }
                if (p.canUnmute && p.isMuted) {
                    TextButton(enabled = !busy, onClick = {
                        selected = null
                        run { engine.muteParticipant(p.key, false) }
                    }) { Text("Разрешить говорить") }
                } else if (p.canMute && !p.isMuted) {
                    TextButton(enabled = !busy, onClick = {
                        selected = null
                        run { engine.muteParticipant(p.key, true) }
                    }) { Text("Заглушить для всех") }
                }
            },
            dismissButton = { TextButton(onClick = { selected = null }) { Text("Закрыть") } },
        )
    }
}

/** Поверхность видеопотока [endpointId] движка: подключение и отключение привязаны именно к этому приёмнику. */
@Composable
private fun EngineVideo(
    engine: GroupCallEngine,
    endpointId: String,
    modifier: Modifier,
    onFirstFrame: () -> Unit,
) {
    val holder = remember(endpointId) { arrayOfNulls<VideoSink>(1) }
    VideoSurface(
        videoSinkSetter = { sink ->
            if (sink != null) {
                holder[0] = sink
                engine.attachVideo(endpointId, sink)
            } else {
                holder[0]?.let { engine.detachVideo(endpointId, it) }
                holder[0] = null
            }
        },
        modifier = modifier,
        isOverlay = true,
        scalingType = RendererCommon.ScalingType.SCALE_ASPECT_FIT,
        onFirstFrame = onFirstFrame,
    )
}

/** Видеоплитка: кадры, подпись и состояние («Ждём видео…», «Видео на паузе»); [overlay] — кнопки поверх. */
@Composable
private fun VideoTile(
    engine: GroupCallEngine,
    v: GroupVideoSource,
    who: String,
    height: androidx.compose.ui.unit.Dp?,
    modifier: Modifier,
    square: Boolean = false,
    overlay: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    var gotFrame by remember(v.endpointId) { mutableStateOf(false) }
    val shape = if (square) RoundedCornerShape(0.dp) else RoundedCornerShape(12.dp)
    val sized = if (height != null) modifier.height(height) else modifier
    Box(sized.clip(shape).background(Color.Black)) {
        EngineVideo(engine, v.endpointId, Modifier.fillMaxSize()) { gotFrame = true }
        if (!gotFrame || v.paused) {
            Text(
                if (v.paused) tr("Видео на паузе") else tr("Ждём видео…"),
                Modifier.align(Alignment.Center), color = Color.White,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (who.isNotBlank() || v.isScreen) {
            Text(
                who + if (v.isScreen) tr(" · экран") else "",
                Modifier.align(Alignment.BottomStart).padding(8.dp), color = Color.White,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        overlay()
    }
}
