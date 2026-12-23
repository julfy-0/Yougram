package app.yougram.feature.stories.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.i18n.tr
import app.yougram.core.ui.theme.selectionFill
import app.yougram.core.ui.theme.selectionInk
import app.yougram.feature.chat.ui.*
import java.net.URI

internal enum class StoryTool(val title: String, val icon: ImageVector) {
    Clip("Обрезка", Icons.Rounded.ContentCut), Frame("Кадр", Icons.Rounded.Crop),
    Text("Текст", Icons.Rounded.TextFields), Paint("Рисовать", Icons.Rounded.Brush),
    Sticker("Стикеры", Icons.Rounded.EmojiEmotions), Effects("Цвет", Icons.Rounded.Tune),
    Sound("Музыка", Icons.Rounded.MusicNote), Link("Ссылка", Icons.Rounded.Link)
}

internal class ToolState {
    var tool by mutableStateOf<StoryTool?>(null)
    var color by mutableStateOf(Color.White)
    var size by mutableFloatStateOf(.044f)
    var brush by mutableFloatStateOf(.012f)
    var erasing by mutableStateOf(false)
    var font by mutableStateOf(TextFont.SANS)
    var textPosition by mutableStateOf<Offset?>(null)
    var linkDialog by mutableStateOf(false)
    var playing by mutableStateOf(true)
    fun choose(next: StoryTool?, history: StoryHistory) {
        history.endGesture()
        tool = next
        if (next == StoryTool.Text) textPosition = Offset(.5f, .4f)
        if (next == StoryTool.Link) linkDialog = true
    }
}

internal fun validStoryLink(url: String): Boolean = runCatching {
    val parsed = URI(url)
    parsed.scheme == "https" && !parsed.host.isNullOrBlank() && parsed.userInfo == null && url.length <= 2048
}.getOrDefault(false)

@Composable
internal fun StoryMarks(state: ToolState, history: StoryHistory) {
    val e = history.edit
    val mode = when (state.tool) {
        StoryTool.Text -> EditMode.TEXT
        StoryTool.Sticker -> EditMode.STICKER
        StoryTool.Paint -> if (state.erasing) EditMode.ERASE else EditMode.DRAW
        else -> EditMode.NONE
    }
    EditOverlay(mode, e.strokes, e.texts, state.color, state.brush,
        onStrokes = { history.set(history.edit.copy(strokes = it)) },
        onTexts = { history.set(history.edit.copy(texts = it), "position") },
        onAddTextAt = { state.textPosition = it }, modifier = Modifier.fillMaxSize())
    if (e.link.isNotEmpty()) Canvas(Modifier.fillMaxSize()) {
        drawIntoCanvas { it.nativeCanvas.storyAnnotations(e.copy(strokes = emptyList(), texts = emptyList()), size.width, size.height) }
    }
}

@Composable
private fun StoryChip(title: String, active: Boolean = false, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(onClick = onClick, color = if (active) scheme.selectionFill else scheme.surfaceContainerHighest,
        contentColor = if (active) scheme.selectionInk else scheme.onSurface, shape = CircleShape) {
        Text(tr(title), Modifier.padding(horizontal = 14.dp, vertical = 10.dp), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun Options(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, content = content)
}

@Composable
internal fun StoryPanel(state: ToolState, history: StoryHistory, media: PreparedMedia, music: () -> Unit) {
    val e = history.edit
    val panel = state.tool ?: return
    val scheme = MaterialTheme.colorScheme
    Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp), color = scheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().heightIn(max = 216.dp).verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
            when (panel) {
                StoryTool.Clip -> VideoCut(media, history) { state.playing = false }
                StoryTool.Frame -> Options {
                    StoryChip("Вписать", e.crop.zoom == 1f) { history.set(e.copy(crop = StoryCrop())) }
                    StoryChip("Заполнить", e.crop.zoom > 1f) { history.set(e.copy(crop = StoryCrop(media.frame(e).fillZoom))) }
                    StoryChip("Повернуть") { history.set(e.copy(turns = (e.turns + 1) % 4, crop = StoryCrop())) }
                    StoryChip("Отразить", e.mirror) { history.set(e.copy(mirror = !e.mirror)) }
                }
                StoryTool.Paint, StoryTool.Text, StoryTool.Sticker -> {
                    val sticker = panel == StoryTool.Sticker
                    val drawing = panel == StoryTool.Paint
                    Options {
                        if (sticker) {
                            listOf("🔥","❤️","😂","🥰","🤩","🤍","👀","✨","💫","🎉","🎂","⚡","🐈","🌿","🦋","🌙","🌞","🌸","🥂","🎧","🎵","💎","🪩","⭐","🌊","❄️").forEach { emoji ->
                                Text(emoji, Modifier.clip(CircleShape).clickable {
                                    history.set(e.copy(texts = e.texts + OverlayText(emoji, Offset(.5f,.45f),Color.White,.1f,true)))
                                }.padding(7.dp), fontSize = 25.sp)
                            }
                        } else {
                            if (drawing) StoryChip("Ластик", state.erasing) { state.erasing = !state.erasing }
                            else StoryChip("+ Текст") { state.textPosition = Offset(.5f,.4f) }
                            listOf(Color.White,Color.Black,Color(0xfff75566),Color(0xffffa032),Color(0xffffdf54),
                                Color(0xff61dda4),Color(0xff5dbeff),Color(0xffbc8cff),Color(0xffff90ca)).forEach { color ->
                                Box(Modifier.size(38.dp).clip(CircleShape).background(color)
                                    .border(if (state.color == color) 3.dp else 1.dp, if (state.color == color) scheme.primary else scheme.outlineVariant, CircleShape)
                                    .clickable {
                                        state.color = color
                                        state.erasing = false
                                        if (!drawing) e.texts.indexOfLast { !it.sticker }.takeIf { it >= 0 }?.let { i ->
                                            history.set(e.copy(texts = e.texts.toMutableList().also { it[i] = it[i].copy(color = color) }))
                                        }
                                    })
                            }
                        }
                    }
                    val index = e.texts.indexOfLast { it.sticker == sticker }
                    if (!drawing && index >= 0) Options {
                        StoryChip("Удалить") { history.set(e.copy(texts = e.texts.toMutableList().also { it.removeAt(index) })) }
                        if (!sticker) TextFont.entries.forEach { font ->
                            StoryChip(font.label, e.texts[index].font == font) {
                                state.font = font
                                history.set(e.copy(texts = e.texts.toMutableList().also { it[index] = it[index].copy(font = font) }))
                            }
                        }
                    }
                    if (drawing || index >= 0) Slider(
                        value = if (drawing) state.brush else e.texts[index].size,
                        onValueChange = { value ->
                            if (drawing) state.brush = value else {
                                if (!sticker) state.size = value
                                history.set(e.copy(texts = e.texts.toMutableList().also { it[index] = it[index].copy(size = value) }), "size")
                            }
                        }, valueRange = if (drawing) .003f.. .06f else .015f.. .22f,
                        onValueChangeFinished = history::endGesture, modifier = Modifier.padding(horizontal = 18.dp))
                }
                StoryTool.Effects -> {
                    Options {
                        FilterPreset.entries.forEach { p ->
                            StoryChip(p.label, p == e.adjust.preset) {
                                history.set(e.copy(adjust = if (p == FilterPreset.ORIGINAL) Adjust() else e.adjust.copy(preset = p)))
                            }
                        }
                    }
                    var prop by remember { mutableIntStateOf(0) }
                    val a = e.adjust
                    Options {
                        listOf("Яркость","Контраст","Насыщенность","Теплота","Экспозиция","Оттенок","Выцветание").forEachIndexed { i,name ->
                            StoryChip(name, prop == i) { prop = i }
                        }
                    }
                    Slider(listOf(a.brightness,a.contrast,a.saturation,a.warmth,a.exposure,a.tint,a.fade)[prop],
                        onValueChange = { n ->
                            val adjust = when (prop) {
                                0 -> a.copy(brightness = n)
                                1 -> a.copy(contrast = n)
                                2 -> a.copy(saturation = n)
                                3 -> a.copy(warmth = n)
                                4 -> a.copy(exposure = n)
                                5 -> a.copy(tint = n)
                                else -> a.copy(fade = n)
                            }
                            history.set(e.copy(adjust = adjust), "adjust$prop")
                        }, valueRange = if (prop == 6) 0f..1f else -1f..1f,
                        onValueChangeFinished = history::endGesture, modifier = Modifier.padding(horizontal = 18.dp))
                }
                StoryTool.Sound -> {
                    Options {
                        StoryChip(if (e.soundtrack == null) "Добавить музыку" else "Заменить музыку", onClick = music)
                        if (media.isVideo) StoryChip(if (e.muted) "Звук выключен" else "Звук видео", !e.muted) {
                            history.set(e.copy(muted = !e.muted))
                        }
                        if (e.soundtrack != null) StoryChip("Убрать музыку") { history.set(e.copy(soundtrack = null, musicStart = 0)) }
                    }
                    e.soundtrack?.let { path ->
                        val length by produceState(0L, path) { value = videoDurationMs(path) }
                        if (length > 1000) {
                            Text(tr("Музыка с {0} с", e.musicStart / 1000), Modifier.padding(horizontal = 18.dp))
                            Slider(e.musicStart.toFloat(), { history.set(e.copy(musicStart = it.toLong()), "music") },
                                Modifier.padding(horizontal = 18.dp), valueRange = 0f..(length-1000).toFloat(),
                                onValueChangeFinished = history::endGesture)
                        }
                        if (!media.isVideo) Options {
                            listOf(5,10,15,30,60).forEach { sec ->
                                StoryChip("$sec с", e.duration == sec*1000L) { history.set(e.copy(endMs = sec*1000L)) }
                            }
                        }
                    }
                }
                StoryTool.Link -> Options {
                    StoryChip("Ссылка") { state.linkDialog = true }
                    if (e.link.isNotEmpty()) StoryChip("Убрать") { history.set(e.copy(link = "")) }
                }
            }
        }
    }
}

@Composable
internal fun StoryTextDialog(state: ToolState, history: StoryHistory) {
    val position = state.textPosition
    val link = state.linkDialog
    if (!link && position == null) return
    var value by remember(position, link) { mutableStateOf(if (link) history.edit.link.ifBlank { "https://" } else "") }
    val close = { state.textPosition = null; state.linkDialog = false }
    AlertDialog(onDismissRequest = close, title = { Text(tr(if (link) "Ссылка" else "Текст на истории")) },
        text = {
            OutlinedTextField(value, { value = it.take(if (link) 2048 else 90) }, singleLine = true,
                placeholder = { Text(if (link) "https://…" else tr("Введите текст")) })
        }, confirmButton = {
            TextButton(enabled = if (link) validStoryLink(value.trim()) else value.isNotBlank(), onClick = {
                val e = history.edit
                if (link) history.set(e.copy(link = value.trim()))
                else if (position != null) history.set(e.copy(texts = e.texts + OverlayText(value.trim(), position,
                    state.color, minOf(state.size, .84f / value.trim().length), font = state.font)))
                close()
            }) { Text(tr("Добавить")) }
        }, dismissButton = { TextButton(onClick = close) { Text(tr("Отмена")) } })
}

@Composable
internal fun StoryContacts(
    contacts: suspend () -> List<app.yougram.feature.chat.data.ContactItem>,
    selected: LongArray,
    close: () -> Unit,
    done: (LongArray) -> Unit,
) {
    var ids by remember { mutableStateOf(selected.toSet()) }
    var query by remember { mutableStateOf("") }
    val users by produceState<List<app.yougram.feature.chat.data.ContactItem>?>(null) {
        value = try { contacts() }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { emptyList() }
        ids = ids.intersect(value.orEmpty().map { it.id }.toSet())
    }
    val visible = remember(users, query) { users.orEmpty().filter { it.name.contains(query.trim(), true) } }
    AlertDialog(onDismissRequest = close, title = { Text(tr("Выберите контакты")) }, text = {
        Column {
            OutlinedTextField(query, { query = it }, placeholder = { Text(tr("Поиск")) }, singleLine = true)
            if (users == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            else if (visible.isEmpty()) Text(tr("Нет контактов"), Modifier.padding(vertical = 12.dp))
            androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 320.dp)) {
                items(visible.size, key = { visible[it].id }) { index ->
                    val user = visible[index]
                    Row(Modifier.fillMaxWidth().clickable { ids = if (user.id in ids) ids - user.id else ids + user.id }
                        .heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(user.id in ids, null)
                        Text(user.name, Modifier.padding(start = 12.dp))
                    }
                }
            }
        }
    }, confirmButton = {
        TextButton(onClick = { done(ids.toLongArray()) }, enabled = ids.isNotEmpty() && users != null) {
            Text(tr("Готово") + " · ${ids.size}")
        }
    }, dismissButton = { TextButton(onClick = close) { Text(tr("Отмена")) } })
}
