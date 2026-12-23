package app.yougram.feature.stories.ui

import app.yougram.feature.settings.component.CheckSwitch
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import app.yougram.feature.chat.ui.videoDurationMs
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.Image
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import app.yougram.core.ui.theme.selectionFill
import app.yougram.core.ui.theme.selectionInk
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.tr
import app.yougram.feature.stories.data.StoryAudience

internal val LocalCreateStory = staticCompositionLocalOf<() -> Unit> { {} }

@Composable
internal fun StoryComposer(vm: StoryComposerViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val draft by vm.draft.collectAsState()
    var caption by rememberSaveable { mutableStateOf("") }
    var audience by rememberSaveable { mutableStateOf(StoryAudience.Contacts) }
    var hours by rememberSaveable { mutableIntStateOf(24) }
    var protect by rememberSaveable { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) vm.select(context, uri)
    }
    fun pick() = picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageAndVideo))
    var started by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (!started) { started = true; pick() } }
    LaunchedEffect(draft.confirmed) {
        draft.confirmed?.let { ok ->
            Toast.makeText(context, tr(if (ok) "История опубликована" else "Загрузка продолжается в Telegram"), Toast.LENGTH_LONG).show()
            onBack()
        }
    }
    BackHandler(enabled = draft.publishing) {}
    StoryEditor(draft, caption, { caption = it }, audience, { audience = it }, hours, { hours = it },
        protect, { protect = it }, onPick = { pick() }, onClose = onBack,
        history = vm.history, camera = storyCamera(vm), contacts = vm::contacts,
        onPublish = { vm.publish(context.applicationContext, caption, audience, hours, protect, it) })
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun StoryEditor(
    draft: StoryDraft, caption: String, onCaption: (String) -> Unit,
    audience: StoryAudience, onAudience: (StoryAudience) -> Unit, hours: Int, onHours: (Int) -> Unit,
    protect: Boolean, onProtect: (Boolean) -> Unit, onPick: () -> Unit, onClose: () -> Unit,
    history: StoryHistory, camera: (Boolean) -> Unit,
    contacts: suspend () -> List<app.yougram.feature.chat.data.ContactItem> = { emptyList() },
    onPublish: (StoryEdits) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val media = draft.media
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tools = remember(media?.path) { ToolState() }
    val edit = history.edit
    var saving by remember { mutableStateOf(false) }
    var sourceMenu by remember { mutableStateOf(false) }
    var discard by remember { mutableStateOf(false) }
    val enabled = !draft.busy && !saving && draft.confirmed == null
    val focus = LocalFocusManager.current
    var recipients by rememberSaveable { mutableStateOf(longArrayOf()) }
    var choosePeople by remember { mutableStateOf(false) }
    if (choosePeople) StoryContacts(contacts, recipients, { choosePeople = false }) {
        recipients = it
        choosePeople = false
        onAudience(StoryAudience.Selected)
    }
    var sharing by rememberSaveable(media?.path) { mutableStateOf(false) }
    var period by remember { mutableStateOf(false) }
    val close = {
        if (media != null && (caption.isNotBlank() || history.hasUndo)) discard = true else onClose()
    }
    BackHandler(!sharing && !draft.publishing) {
        when {
            saving -> Unit
            tools.tool != null -> tools.choose(null, history)
            else -> close()
        }
    }
    if (discard) AlertDialog(onDismissRequest = { discard = false }, title = { Text(tr("Отменить изменения?")) },
        confirmButton = { TextButton(onClick = onClose) { Text(tr("Выйти")) } },
        dismissButton = { TextButton(onClick = { discard = false }) { Text(tr("Продолжить")) } })
    val music = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null && media != null) scope.launch {
            saving = true
            try {
                val file = importStoryFile(context, uri, true)
                if (videoDurationMs(file.path) < 1000) {
                    file.delete()
                    error("audio")
                }
                history.set(history.edit.copy(soundtrack = file.path, musicStart = 0))
                tools.playing = true
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { Toast.makeText(context, tr("Не удалось добавить музыку"), Toast.LENGTH_SHORT).show() }
            finally { saving = false }
        }
    }
    StoryTextDialog(tools, history)
    LaunchedEffect(draft.error) { if (draft.error != null) sharing = false }
    val darkButton = Color.Black.copy(alpha = .46f)
    val action = ButtonDefaults.buttonColors(containerColor = scheme.selectionFill, contentColor = scheme.selectionInk)
    Surface(Modifier.fillMaxSize(), color = Color.Black, contentColor = Color.White) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.aspectRatio(9f / 16f).clip(RoundedCornerShape(18.dp))
                    .background(Color(0xff17191e)), contentAlignment = Alignment.Center) {
                    if (draft.preparing) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            CircularProgressIndicator()
                            Text(tr("Подготовка…"))
                        }
                    } else if (media != null) key(media.path) {
                        StoryStage(media, history, tools.playing && enabled && !sharing && !discard &&
                            tools.textPosition == null && !tools.linkDialog, enabled && (tools.tool == null || tools.tool == StoryTool.Frame))
                        StoryMarks(tools, history)
                    } else {
                        TextButton(onClick = onPick, colors = action) {
                            Icon(Icons.Rounded.AddPhotoAlternate, null)
                            Text(tr("Фото или видео"), Modifier.padding(start = 8.dp))
                        }
                    }
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = .35f), .22f to Color.Transparent,
                        .72f to Color.Transparent, 1f to Color.Black.copy(alpha = .5f))))
                    Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = close, enabled = !draft.publishing && !saving, modifier = Modifier.background(darkButton, CircleShape)) {
                            Icon(Icons.Rounded.Close, tr("Закрыть"), tint = Color.White)
                        }
                        if (media != null && enabled) {
                            IconButton(onClick = history::undo, enabled = history.hasUndo) {
                                Icon(Icons.Rounded.Undo, tr("Отменить"), tint = Color.White.copy(alpha = if (history.hasUndo) 1f else .45f))
                            }
                            IconButton(onClick = history::redo, enabled = history.hasRedo) {
                                Icon(Icons.Rounded.Redo, tr("Вернуть"), tint = Color.White.copy(alpha = if (history.hasRedo) 1f else .45f))
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        if (media != null && enabled) {
                            IconButton(onClick = {
                                saving = true
                                scope.launch {
                                    try {
                                        saveStory(context, media, edit)
                                        Toast.makeText(context, tr("Сохранено в галерею"), Toast.LENGTH_SHORT).show()
                                    } catch (e: CancellationException) { throw e }
                                    catch (_: Exception) { Toast.makeText(context, tr("Не удалось сохранить историю"), Toast.LENGTH_LONG).show() }
                                    finally { saving = false }
                                }
                            }) { Icon(Icons.Rounded.Download, tr("Сохранить в галерею"), tint = Color.White) }
                            Box {
                                Row(Modifier.clip(CircleShape).background(darkButton)
                                    .clickable(enabled = enabled && draft.premium) { period = true }
                                    .heightIn(min = 48.dp).padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Schedule, tr("Срок показа"), Modifier.size(19.dp), tint = Color.White)
                                    Text(tr("{0} ч", hours), Modifier.padding(start = 6.dp),
                                        color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                                DropdownMenu(period, { period = false }, shape = RoundedCornerShape(20.dp)) {
                                    listOf(6, 12, 24, 48).forEach { h ->
                                        DropdownMenuItem(text = { Text(tr("{0} ч", h)) },
                                            trailingIcon = { if (h == hours) Icon(Icons.Rounded.Check, null) },
                                            onClick = { onHours(h); period = false })
                                    }
                                }
                            }
                        }
                    }
                    if (media != null && enabled && tools.tool == null) {
                        BasicTextField(caption, onCaption, Modifier.align(Alignment.BottomCenter)
                            .fillMaxWidth().padding(12.dp).background(Color.Black.copy(alpha = .54f), RoundedCornerShape(24.dp))
                            .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 11.dp),
                            enabled = enabled, maxLines = 4, cursorBrush = SolidColor(Color.White),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                            decorationBox = { input ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (caption.isEmpty()) Text(tr("Добавить подпись…"), color = Color.White.copy(alpha = .8f))
                                    input()
                                }
                            })
                    }
                }
            }
            if (saving) LinearProgressIndicator(Modifier.fillMaxWidth())
            draft.error?.let { Text(it, color = Color(0xffffb4ab), modifier = Modifier.padding(10.dp)) }
            if (media != null && enabled && tools.tool != null) {
                StoryPanel(tools, history, media) { music.launch(arrayOf("audio/*")) }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    IconButton(onClick = { sourceMenu = true }, enabled = enabled) {
                        Icon(Icons.Rounded.AddPhotoAlternate, tr("Выбрать другой файл"), tint = Color.White)
                    }
                    DropdownMenu(sourceMenu, { sourceMenu = false }, shape = RoundedCornerShape(22.dp)) {
                        DropdownMenuItem(text = { Text(tr("Галерея")) }, onClick = { sourceMenu = false; onPick() })
                        DropdownMenuItem(text = { Text(tr("Снять фото")) }, onClick = { sourceMenu = false; camera(false) })
                        DropdownMenuItem(text = { Text(tr("Снять видео")) }, onClick = { sourceMenu = false; camera(true) })
                    }
                }
                if (media?.isVideo == true || edit.soundtrack != null) {
                    IconButton(onClick = { tools.playing = !tools.playing }, enabled = enabled) {
                        Icon(if (tools.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, tr("Воспроизведение"), tint = Color.White)
                    }
                }
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
                    if (media != null && enabled) StoryTool.entries.forEach { tool ->
                        if (media.isVideo || tool != StoryTool.Clip) {
                            val selected = tools.tool == tool
                            IconButton(onClick = {
                                focus.clearFocus()
                                tools.choose(if (selected) null else tool, history)
                            }, modifier = Modifier.background(if (selected) scheme.selectionFill else Color.Transparent, CircleShape)) {
                                Icon(tool.icon, tr(tool.title), tint = if (selected) scheme.selectionInk else Color.White)
                            }
                        }
                    }
                }
                if (tools.tool != null) {
                    FilledTonalIconButton(onClick = { tools.choose(null, history) }, enabled = enabled) {
                        Icon(Icons.Rounded.Check, tr("Готово"))
                    }
                } else Button(onClick = { focus.clearFocus(); sharing = true }, colors = action,
                    enabled = enabled && media != null, contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(tr("Далее"))
                    Icon(Icons.Rounded.ChevronRight, null, Modifier.size(18.dp))
                }
            }
        }
    }
    if (sharing && media != null) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true,
            confirmValueChange = { !draft.publishing || it != SheetValue.Hidden })
        ModalBottomSheet(onDismissRequest = { if (!draft.publishing) sharing = false }, sheetState = sheet) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
                Text(tr("Кто увидит историю?"), style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 16.dp))
                StoryAudience.entries.forEach { option ->
                    val (title, icon) = when (option) {
                        StoryAudience.Everyone -> "Все" to Icons.Rounded.Public
                        StoryAudience.Contacts -> "Контакты" to Icons.Rounded.People
                        StoryAudience.CloseFriends -> "Близкие друзья" to Icons.Rounded.Star
                        StoryAudience.Selected -> (if (recipients.isEmpty()) tr("Выбранные контакты") else
                            tr("Выбранные контакты · {0}", recipients.size)) to Icons.Rounded.PersonAdd
                    }
                    val selected = option == audience
                    val ink = if (selected) scheme.selectionInk else scheme.onSurface
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                        .background(if (selected) scheme.selectionFill else Color.Transparent)
                        .clickable(enabled = enabled) { if (option == StoryAudience.Selected) choosePeople = true else onAudience(option) }
                        .heightIn(min = 56.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, null, tint = ink)
                        Text(tr(title), Modifier.weight(1f).padding(horizontal = 14.dp), color = ink)
                        RadioButton(selected, null, enabled = enabled)
                    }
                }
                Row(Modifier.fillMaxWidth().clickable(enabled = enabled) { onProtect(!protect) }
                    .heightIn(min = 64.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Запретить сохранение"), Modifier.weight(1f))
                    CheckSwitch(protect, null, enabled)
                }
                Button(onClick = { onPublish(edit.copy(recipients = recipients.toList())) },
                    enabled = enabled && (audience != StoryAudience.Selected || recipients.isNotEmpty()), colors = action,
                    modifier = Modifier.padding(vertical = 14.dp).fillMaxWidth().heightIn(min = 52.dp)) {
                    if (draft.publishing) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Rounded.Send, null, Modifier.size(20.dp))
                    Text(tr(if (draft.publishing) "Публикуем…" else "Опубликовать историю"), Modifier.padding(start = 10.dp))
                }
            }
        }
    }
}
