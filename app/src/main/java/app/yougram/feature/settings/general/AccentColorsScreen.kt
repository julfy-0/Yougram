@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package app.yougram.feature.settings.general

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.telegram.AccentColorsStore
import app.yougram.core.telegram.NameColor
import app.yougram.core.telegram.ProfileColor
import app.yougram.core.telegram.getOrThrow
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.settings.component.DangerButton
import app.yougram.feature.settings.component.ExpressiveLoadingBox
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.HubSummaryCard
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn
import app.yougram.feature.settings.component.SettingsStatusText
import dev.g000sha256.tdl.TdlClient
import kotlinx.coroutines.launch

/** Цвет имени и цвет профиля (нужен Premium). Порт PeerColorActivity из Telegram. */
@Composable
fun AccentColorsScreen(client: TdlClient, store: AccentColorsStore, chats: ChatRepository, contentPadding: PaddingValues) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dark = isSystemInDarkTheme()
    var loaded by remember { mutableStateOf(false) }
    var premium by remember { mutableStateOf(false) }
    var nameId by remember { mutableIntStateOf(-1) }
    var nameBg by remember { mutableLongStateOf(0L) }
    var profileId by remember { mutableIntStateOf(-1) }
    var profileBg by remember { mutableLongStateOf(0L) }
    var userName by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    // Какой эмодзи-фон выбирается: 0 — диалог закрыт, 1 — имя, 2 — профиль.
    var bgPicker by remember { mutableIntStateOf(0) }

    val nameColors by store.nameColors.collectAsState()
    val nameAvailable by store.nameAvailable.collectAsState()
    val profileColors by store.profileColors.collectAsState()
    val profileAvailable by store.profileAvailable.collectAsState()

    fun fail(e: Throwable) {
        Toast.makeText(context, e.message ?: tr("Ошибка"), Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(Unit) {
        try {
            val me = client.getMe().getOrThrow()
            premium = me.isPremium
            userName = listOf(me.firstName, me.lastName).filter { it.isNotBlank() }.joinToString(" ")
            nameId = me.accentColorId
            nameBg = me.backgroundCustomEmojiId
            profileId = me.profileAccentColorId
            profileBg = me.profileBackgroundCustomEmojiId
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            fail(e)
        }
        loaded = true
    }

    fun applyName(id: Int, emoji: Long) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                client.setAccentColor(accentColorId = id, backgroundCustomEmojiId = emoji).getOrThrow()
                nameId = id
                nameBg = emoji
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e)
            }
            busy = false
        }
    }

    fun applyProfile(id: Int, emoji: Long) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                client.setProfileAccentColor(profileAccentColorId = id, profileBackgroundCustomEmojiId = emoji).getOrThrow()
                profileId = id
                profileBg = emoji
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e)
            }
            busy = false
        }
    }

    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SettingsPageColumn(contentPadding) {
            if (!loaded) {
                ExpressiveLoadingBox()
                return@SettingsPageColumn
            }
            HubSummaryCard(
                title = "Цвета профиля и имени",
                subtitle = "Цвет вашего имени в чатах и фон профиля",
                icon = Icons.Filled.Palette,
                polygon = MaterialShapes.Sunny,
                chips = listOf((if (premium) tr("Premium") else tr("Нужен Premium")) to premium),
            )

            val selectedName = nameColors.firstOrNull { it.id == nameId }
            val selectedProfile = profileColors.firstOrNull { it.id == profileId }
            Preview(userName.ifBlank { tr("Вы") }, selectedName?.let { nameColor(it, dark) }, selectedProfile, dark)

            if (!premium) SettingsStatusText("Менять цвета можно только с Telegram Premium.")

            ExpressiveSectionHeader("Цвет имени", count = nameColors.size)
            if (nameColors.isEmpty()) {
                SettingsStatusText("Список цветов ещё не получен от Telegram. Попробуйте позже.")
            } else {
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    nameColors.forEach { c ->
                        val open = premium && c.id in nameAvailable && !busy
                        Swatch(
                            brush = Brush.linearGradient(nameColor(c, dark).let { listOf(it, it) }),
                            selected = c.id == nameId,
                            locked = !(premium && c.id in nameAvailable),
                        ) { if (open) applyName(c.id, nameBg) }
                    }
                }
            }

            EmojiBackgroundRow(chats, tr("Эмодзи-фон имени"), nameBg, premium && !busy) { bgPicker = 1 }

            ExpressiveSectionHeader("Цвет профиля", count = profileColors.size)
            if (profileColors.isEmpty()) {
                SettingsStatusText("Список цветов профиля ещё не получен от Telegram. Попробуйте позже.")
            } else {
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    profileColors.forEach { c ->
                        val open = premium && c.id in profileAvailable && !busy
                        Swatch(
                            brush = profileBrush(c, dark),
                            selected = c.id == profileId,
                            locked = !(premium && c.id in profileAvailable),
                        ) { if (open) applyProfile(c.id, profileBg) }
                    }
                }
                if (premium && profileId != -1) {
                    DangerButton("Сбросить цвет профиля", Icons.Filled.Close, onClick = { applyProfile(-1, 0L) })
                }
            }
            EmojiBackgroundRow(
                chats, tr("Эмодзи-фон профиля"), profileBg,
                premium && !busy && profileId != -1,
            ) { bgPicker = 2 }
            if (premium && profileId == -1) SettingsStatusText("Чтобы выбрать эмодзи-фон профиля, сначала выберите цвет профиля.")
        }
    }

    if (bgPicker != 0) {
        val forName = bgPicker == 1
        AlertDialog(
            onDismissRequest = { bgPicker = 0 },
            title = { Text(if (forName) "Эмодзи-фон имени" else "Эмодзи-фон профиля") },
            text = {
                EmojiIdPicker(
                    chats = chats,
                    // getDefaultBackgroundCustomEmojis в этой версии TDLib нет: набор по умолчанию пуст, эмодзи выбираются поиском.
                    defaults = { emptyList() },
                    selected = if (forName) nameBg else profileBg,
                    enabled = !busy,
                    onPick = { id ->
                        bgPicker = 0
                        if (forName) applyName(nameId, id) else applyProfile(profileId, id)
                    },
                    gridHeight = 240.dp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    bgPicker = 0
                    if (forName) applyName(nameId, 0L) else applyProfile(profileId, 0L)
                }) { Text("Убрать эмодзи") }
            },
            dismissButton = { TextButton(onClick = { bgPicker = 0 }) { Text("Закрыть") } },
        )
    }
}

/** Строка «Эмодзи-фон …»: показывает выбранный эмодзи и открывает выбор. */
@Composable
private fun EmojiBackgroundRow(chats: ChatRepository, title: String, current: Long, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        androidx.compose.foundation.layout.Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            if (current != 0L) Box(Modifier.size(28.dp)) { StatusEmoji(chats, current, 28.dp) }
            else Text(tr("Нет"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun rgb(v: Int): Color = Color(0xFF000000.toInt() or v)

/** Встроенные цвета имени (id 0–6) приходят без палитры — подставляем стандартные цвета Telegram. */
private val BUILT_IN = intArrayOf(0xCC5049, 0xD67722, 0x955CDB, 0x40A920, 0x309EBA, 0x368AD1, 0xC7508B)

private fun nameColor(c: NameColor, dark: Boolean): Color {
    val list = (if (dark) c.dark else c.light).ifEmpty { c.light }.ifEmpty { c.dark }
    return rgb(list.firstOrNull() ?: BUILT_IN[c.builtIn.coerceIn(0, BUILT_IN.lastIndex)])
}

private fun profileBrush(c: ProfileColor, dark: Boolean): Brush {
    val bg = (if (dark) c.darkBackground else c.lightBackground).ifEmpty { c.lightBackground }
    val colors = bg.map(::rgb).ifEmpty { listOf(Color.Gray) }
    return Brush.verticalGradient(if (colors.size == 1) listOf(colors[0], colors[0]) else colors)
}

@Composable
private fun Preview(name: String, nameColor: Color?, profile: ProfileColor?, dark: Boolean) {
    val bg = if (profile != null) profileBrush(profile, dark)
    else Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.surfaceContainerHigh))
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(bg).padding(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(name, fontWeight = FontWeight.Bold, color = if (profile != null) Color.White else MaterialTheme.colorScheme.onSurface)
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(Modifier.padding(12.dp)) {
                    Text(name, color = nameColor ?: MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    Text("Так выглядит ваше имя в чатах", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Swatch(brush: Brush, selected: Boolean, locked: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(brush)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(22.dp))
        } else if (locked) {
            Box(Modifier.size(44.dp).background(Color.Black.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Lock, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}
