@file:OptIn(ExperimentalLayoutApi::class)

package app.yougram.feature.groupadmin.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.telegram.AccentColorsStore
import app.yougram.core.telegram.NameColor
import app.yougram.core.telegram.ProfileColor
import app.yougram.core.ui.component.LoadingIndicator
import app.yougram.core.ui.component.TextButton
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.groupadmin.data.ChannelAppearance
import app.yougram.feature.settings.general.EmojiIdPicker
import app.yougram.feature.settings.general.StatusEmoji

private fun rgb(v: Int): Color = Color(0xFF000000.toInt() or v)
private val BUILT_IN = intArrayOf(0xCC5049, 0xD67722, 0x955CDB, 0x40A920, 0x309EBA, 0x368AD1, 0xC7508B)

private fun nameTint(c: NameColor, dark: Boolean): Color {
    val list = (if (dark) c.dark else c.light).ifEmpty { c.light }.ifEmpty { c.dark }
    return rgb(list.firstOrNull() ?: BUILT_IN[c.builtIn.coerceIn(0, BUILT_IN.lastIndex)])
}

private fun profileBrush(c: ProfileColor, dark: Boolean): Brush {
    val bg = (if (dark) c.darkBackground else c.lightBackground).ifEmpty { c.lightBackground }
    val colors = bg.map(::rgb).ifEmpty { listOf(Color.Gray) }
    return Brush.verticalGradient(if (colors.size == 1) listOf(colors[0], colors[0]) else colors)
}

/**
 * Вкладка «Вид»: цвет имени и профиля канала и их эмодзи-фоны. Под заблокированными цветами — уровень канала,
 * с которого цвет доступен (берётся из getChatBoostFeatures). Нажатие на закрытый цвет ничего не меняет, а
 * показывает, сколько уровней не хватает.
 */
@Composable
fun ChannelLookTab(
    look: ChannelAppearance?,
    error: String?,
    busy: Boolean,
    colors: AccentColorsStore,
    chats: ChatRepository?,
    onApply: (forProfile: Boolean, colorId: Int, emojiId: Long) -> Unit,
) {
    if (look == null) {
        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            if (error != null) Text(error, color = MaterialTheme.colorScheme.error) else LoadingIndicator()
        }
        return
    }
    val dark = isSystemInDarkTheme()
    val nameColors by colors.nameColors.collectAsState()
    val profileColors by colors.profileColors.collectAsState()
    var picker by remember { mutableIntStateOf(0) } // 1 — эмодзи-фон имени, 2 — профиля
    var hint by remember { mutableStateOf<String?>(null) }

    fun need(levelNeeded: Int) = levelNeeded > look.level

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            tr("Уровень канала: {0}", look.level) + (if (look.isChannel) "" else " · " + tr("группа")),
            style = MaterialTheme.typography.titleMedium,
        )
        hint?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }

        Text("Цвет имени", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            nameColors.forEach { c ->
                val lvl = look.nameColorLevels[c.id] ?: 1
                Swatch(Brush.linearGradient(nameTint(c, dark).let { listOf(it, it) }), c.id == look.nameColorId, need(lvl), lvl) {
                    if (busy) return@Swatch
                    if (need(lvl)) hint = tr("Для этого цвета нужен {0}-й уровень канала", lvl)
                    else { hint = null; onApply(false, c.id, look.nameBgId) }
                }
            }
        }
        BgRow(tr("Эмодзи-фон имени"), look.nameBgId, chats, need(look.minNameBgLevel), look.minNameBgLevel) {
            if (need(look.minNameBgLevel)) hint = tr("Эмодзи-фон имени открывается с {0}-го уровня", look.minNameBgLevel)
            else { hint = null; picker = 1 }
        }

        Text("Цвет профиля", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            profileColors.forEach { c ->
                val lvl = look.profileColorLevels[c.id] ?: 1
                Swatch(profileBrush(c, dark), c.id == look.profileColorId, need(lvl), lvl) {
                    if (busy) return@Swatch
                    if (need(lvl)) hint = tr("Для этого цвета нужен {0}-й уровень канала", lvl)
                    else { hint = null; onApply(true, c.id, look.profileBgId) }
                }
            }
        }
        if (look.profileColorId != -1) {
            TextButton(onClick = { if (!busy) onApply(true, -1, 0L) }) { Text("Сбросить цвет профиля") }
        }
        BgRow(tr("Эмодзи-фон профиля"), look.profileBgId, chats, need(look.minProfileBgLevel) || look.profileColorId == -1, look.minProfileBgLevel) {
            when {
                need(look.minProfileBgLevel) -> hint = tr("Эмодзи-фон профиля открывается с {0}-го уровня", look.minProfileBgLevel)
                look.profileColorId == -1 -> hint = tr("Сначала выберите цвет профиля")
                else -> { hint = null; picker = 2 }
            }
        }
        if (nameColors.isEmpty() && profileColors.isEmpty()) {
            Text("Список цветов ещё не получен от Telegram. Попробуйте позже.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (picker != 0 && chats != null) {
        val forProfile = picker == 2
        AlertDialog(
            onDismissRequest = { picker = 0 },
            title = { Text(if (forProfile) "Эмодзи-фон профиля" else "Эмодзи-фон имени") },
            text = {
                EmojiIdPicker(
                    chats = chats,
                    defaults = { emptyList() },
                    selected = if (forProfile) look.profileBgId else look.nameBgId,
                    enabled = !busy,
                    onPick = { id ->
                        picker = 0
                        if (forProfile) onApply(true, look.profileColorId, id) else onApply(false, look.nameColorId, id)
                    },
                    gridHeight = 240.dp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    picker = 0
                    if (forProfile) onApply(true, look.profileColorId, 0L) else onApply(false, look.nameColorId, 0L)
                }) { Text("Убрать эмодзи") }
            },
            dismissButton = { TextButton(onClick = { picker = 0 }) { Text("Закрыть") } },
        )
    }
}

@Composable
private fun Swatch(brush: Brush, selected: Boolean, locked: Boolean, level: Int, onClick: () -> Unit) {
    Column(Modifier.width(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(brush).clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(22.dp))
            else if (locked) Box(Modifier.size(44.dp).background(Color.Black.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Lock, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        if (locked) Text("ур. $level", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BgRow(title: String, current: Long, chats: ChatRepository?, locked: Boolean, level: Int, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            when {
                current != 0L && chats != null -> Box(Modifier.size(28.dp)) { StatusEmoji(chats, current, 28.dp) }
                locked -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.Lock, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("ур. $level", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> Text(tr("Нет"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
