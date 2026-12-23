@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.calls.ui

import app.yougram.core.ui.motionBlurVertical
import app.yougram.core.ui.lazyItemAppear
import app.yougram.core.i18n.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import app.yougram.core.ui.component.EmptyPanel
import app.yougram.core.ui.component.SectionHeading
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Videocam
import app.yougram.core.ui.component.LoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import app.yougram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest.permission.CAMERA
import android.Manifest.permission.RECORD_AUDIO
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.settings.PlateArea
import app.yougram.core.ui.component.FileAvatar
import app.yougram.core.ui.glass.plateColor
import app.yougram.feature.chat.data.CallItem
import app.yougram.feature.chat.data.CallKind
import app.yougram.feature.settings.component.ConnectedChoiceGroup
import app.yougram.feature.settings.component.segmentShape
import java.util.Date

@Composable
fun CallsScreen(
    viewModel: CallsViewModel,
    contentPadding: PaddingValues,
    onOpenChat: (Long) -> Unit,
    onCall: (Long, Boolean) -> Unit,
    /** Строка поиска из нижней/верхней панели; пусто — показываем все звонки. */
    query: String = "",
) {
    val state by viewModel.state.collectAsState()
    val listState = rememberLazyListState()
    val hidden by viewModel.hiddenIds.collectAsState()
    val calls = remember(state.calls, query, hidden) {
        val q = query.trim()
        state.calls.filter { it.chatId !in hidden && it.title.contains(q, ignoreCase = true) }
    }
    val shortcuts = remember(calls, query, state.onlyMissed) {
        if (query.isBlank() && !state.onlyMissed) recentCallPeers(calls) else emptyList()
    }
    val zone = ZoneId.systemDefault()
    val days = remember(calls, zone) { callsByDay(calls, zone) }
    val today = LocalDate.now(zone)
    val context = androidx.compose.ui.platform.LocalContext.current
    var choice by remember { mutableStateOf<CallItem?>(null) }
    var pending by remember { mutableStateOf<Pair<Long, Boolean>?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val (userId, video) = pending ?: return@rememberLauncherForActivityResult
        pending = null
        if (result[RECORD_AUDIO] == true && (!video || result[CAMERA] == true)) onCall(userId, video)
        else android.widget.Toast.makeText(context, tr("Для звонка нужны разрешения"), android.widget.Toast.LENGTH_SHORT).show()
    }
    choice?.takeUnless { it.chatId in hidden }?.let { peer ->
        fun start(video: Boolean) {
            choice = null
            val userId = peer.userId ?: return
            pending = userId to video
            permission.launch(if (video) arrayOf(RECORD_AUDIO, CAMERA) else arrayOf(RECORD_AUDIO))
        }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { choice = null },
            icon = { FileAvatar(peer.title, peer.avatarFileId, viewModel::fileState, size = 64.dp) },
            title = { Text(peer.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    listOf(false, true).forEachIndexed { index, video ->
                        Surface(onClick = { start(video) }, shape = segmentShape(index, 2),
                            color = MaterialTheme.colorScheme.secondaryContainer) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(if (video) Icons.Filled.Videocam else Icons.Filled.Call, null)
                                Text(if (video) "Видеозвонок" else "Аудиозвонок", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { choice = null }) { Text("Отмена") } },
        )
    }

    LaunchedEffect(listState, state.calls.size, state.onlyMissed) {
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            last >= info.totalItemsCount - 8
        }.collect { nearEnd -> if (nearEnd) viewModel.loadMore() }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().motionBlurVertical(),
            state = listState,
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item(key = "filter") {
                // Фильтр: «Все» / «Пропущенные» в связанной группе кнопок.
                ConnectedChoiceGroup(
                    options = listOf(false, true),
                    selected = state.onlyMissed,
                    label = { if (it) "Пропущенные" else "Все" },
                    onSelect = viewModel::setOnlyMissed,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }
            if (shortcuts.size >= 2) {
                item(key = "quick") {
                    SectionHeading("Быстрый вызов")
                    LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(shortcuts, key = { it.chatId }) { call ->
                            QuickCall(call, viewModel) { choice = call }
                        }
                    }
                }
            }
            days.forEach { (day, rows) ->
                item(key = "date-$day") { SectionHeading(callDayLabel(day, today), rows.size) }
                itemsIndexed(rows, key = { _, c -> "${c.chatId}:${c.messageId}" }) { index, call ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().lazyItemAppear(listState, "${call.chatId}:${call.messageId}").animateItem(),
                        shape = segmentShape(index, rows.size),
                        color = plateColor(PlateArea.Calls),
                    ) {
                        CallRow(call, viewModel, onCall = { choice = call }) { onOpenChat(call.chatId) }
                    }
                }
            }
            if (state.loading) item("loading") {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    LoadingIndicator(contained = true)
                }
            } else if (state.error != null || calls.isEmpty()) item("status") {
                val missed = state.onlyMissed
                val error = state.error != null
                EmptyPanel(
                    icon = if (missed) Icons.AutoMirrored.Filled.CallMissed else Icons.Filled.Call,
                    title = when {
                        error -> "Не удалось загрузить звонки"
                        query.isNotBlank() -> "Ничего не найдено"
                        missed -> "Нет пропущенных звонков"
                        else -> "Звонков пока нет"
                    },
                    modifier = Modifier.padding(top = 12.dp),
                    description = when {
                        error -> "Проверьте подключение и повторите попытку."
                        query.isNotBlank() -> "Попробуйте другое имя."
                        missed -> null
                        else -> "Откройте личный чат и нажмите на телефон или камеру."
                    },
                    error = error,
                    actionLabel = if (error) "Повторить" else if (missed) "Все звонки" else null,
                    onAction = { if (error) viewModel.retry() else viewModel.setOnlyMissed(false) },
                )
            }
        }
    }
}

internal fun recentCallPeers(visibleCalls: List<CallItem>) = visibleCalls.asSequence()
    .filter { it.userId != null }.distinctBy { it.userId }.take(8).toList()

internal fun callsByDay(visibleCalls: List<CallItem>, zone: ZoneId) =
    visibleCalls.groupBy { Instant.ofEpochSecond(it.date.toLong()).atZone(zone).toLocalDate() }

private fun callDayLabel(day: LocalDate, today: LocalDate): String = when (day) {
    today -> tr("Сегодня")
    today.minusDays(1) -> tr("Вчера")
    else -> {
        val locale = Locale.forLanguageTag(app.yougram.core.i18n.Localization.current)
        day.format(DateTimeFormatter.ofPattern(if (day.year == today.year) "d MMMM" else "d MMMM yyyy", locale))
    }
}

@Composable
private fun QuickCall(call: CallItem, viewModel: CallsViewModel, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onClick, shape = RoundedCornerShape(24.dp), color = colors.surfaceContainerHigh) {
        Column(Modifier.width(90.dp).padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box {
                FileAvatar(call.title, call.avatarFileId, viewModel::fileState, size = 52.dp)
                Box(Modifier.align(Alignment.BottomEnd).size(23.dp)
                    .background(colors.surfaceContainerHigh, CircleShape).padding(2.dp)
                    .background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(if (call.isVideo) Icons.Filled.Videocam else Icons.Filled.Call, tr("Перезвонить"),
                        Modifier.size(13.dp), tint = colors.onPrimary)
                }
            }
            Text(call.title, style = MaterialTheme.typography.labelLarge,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CallRow(call: CallItem, viewModel: CallsViewModel, onCall: () -> Unit, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val bad = call.kind == CallKind.MISSED || call.kind == CallKind.DECLINED
    val color = if (bad) scheme.error else scheme.onSurfaceVariant
    val icon = when {
        call.kind == CallKind.MISSED -> Icons.AutoMirrored.Filled.CallMissed
        call.isOutgoing -> Icons.AutoMirrored.Filled.CallMade
        else -> Icons.AutoMirrored.Filled.CallReceived
    }
    val label = when (call.kind) {
        CallKind.MISSED -> if (call.isOutgoing) "Без ответа" else "Пропущенный"
        CallKind.DECLINED -> "Отклонённый"
        CallKind.OUTGOING -> "Исходящий"
        CallKind.INCOMING -> "Входящий"
    }
    val time = remember(call.date) { java.text.SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(call.date * 1000L)) }
    val details = buildString {
        append(tr(label)).append(" · ").append(time)
        if (call.duration > 0) append(" · ").append(formatDuration(call.duration))
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FileAvatar(
            title = call.title,
            fileId = call.avatarFileId,
            fileState = viewModel::fileState,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                call.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (bad) scheme.error else scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Тип звонка — значок в контейнере: пропущенные подсвечены errorContainer.
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (bad) scheme.errorContainer else scheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (bad) scheme.onErrorContainer else scheme.onSecondaryContainer,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(details, style = MaterialTheme.typography.bodySmall, color = color, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (call.userId != null) {
            FilledTonalIconButton(onClick = onCall) {
                Icon(if (call.isVideo) Icons.Filled.Videocam else Icons.Filled.Call,
                    contentDescription = tr("Перезвонить"))
            }
        }
    }
}

private fun formatDuration(seconds: Int): String {
    val h = seconds / 3600
    val m = seconds % 3600 / 60
    val s = seconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}