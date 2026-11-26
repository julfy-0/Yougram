package app.yougram.feature.settings.extras

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.yougram.core.i18n.tr
import app.yougram.core.ui.component.Avatar
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.extras.AutoReplyStore
import app.yougram.feature.extras.HiddenChatsStore
import app.yougram.feature.extras.MessageNotesStore
import app.yougram.feature.security.data.AppLock
import app.yougram.feature.security.data.LockType
import app.yougram.feature.security.data.VerifyResult
import app.yougram.feature.security.ui.PatternPad
import app.yougram.feature.security.ui.PinEntry
import app.yougram.feature.security.ui.showBiometricPrompt
import app.yougram.feature.settings.component.ChoiceDialog
import app.yougram.feature.settings.component.EditDialog
import app.yougram.feature.settings.component.SectionLabel
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn
import app.yougram.feature.settings.component.SwitchRow
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------
// Скрытые чаты
// ---------------------------------------------------------------------------------------------

/**
 * Скрытые чаты: список открывается по коду приложения или биометрии (если они включены в «Безопасности»).
 * Скрыть чат — долгое нажатие в списке чатов → «Ещё» → «Скрыть чат».
 */
@Composable
fun HiddenChatsScreen(
    chats: ChatRepository,
    appLock: AppLock,
    contentPadding: PaddingValues,
    onOpenChat: (Long) -> Unit,
) {
    val context = LocalContext.current
    val store = remember { HiddenChatsStore.get(context) }
    val hidden by store.ids.collectAsState()
    val all by chats.chats.collectAsState()
    val lock by appLock.settings.collectAsState()

    // Без кода приложения защищать нечем — список открыт; с кодом — каждый вход на экран требует подтверждения.
    var unlocked by remember { mutableStateOf(lock.type == LockType.None) }
    var askCode by remember { mutableStateOf(false) }

    fun startUnlock() {
        val shown = lock.biometric && showBiometricPrompt(
            context, appLock, tr("Скрытые чаты"),
            onSuccess = { unlocked = true },
            onCancel = { askCode = true },
        )
        if (!shown) askCode = true
    }

    SettingsPageColumn(contentPadding) {
        if (!unlocked) {
            SectionLabel("Скрытые чаты")
            SettingGroup {
                item {
                    SettingRow(
                        "Показать скрытые чаты",
                        subtitle = "Нужен код приложения или биометрия",
                        icon = Icons.Filled.Lock,
                        onClick = { startUnlock() },
                    )
                }
            }
            SettingsFootnote("Скрытые чаты не видны в общем списке и не присылают уведомления.")
        } else if (hidden.isEmpty()) {
            SettingsFootnote(
                "Скрытых чатов нет. Выделите чат долгим нажатием в списке, откройте меню «Ещё» и выберите «Скрыть чат».",
            )
        } else {
            SectionLabel(tr("Скрытые чаты ({0})", hidden.size))
            SettingGroup {
                hidden.toList().forEach { id ->
                    item {
                        val chat = all.firstOrNull { it.id == id }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onOpenChat(id) }
                                .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(title = chat?.title ?: "?", path = chat?.avatarPath)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    chat?.title ?: tr("Чат {0}", id),
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (chat != null) {
                                    Text(
                                        chat.lastMessage,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            TextButton(onClick = { store.unhide(id) }) { Text(tr("Показать")) }
                        }
                    }
                }
            }
            SettingsFootnote("«Показать» возвращает чат в общий список.")
        }
    }

    if (askCode) {
        UnlockDialog(
            appLock = appLock,
            patternMode = lock.type == LockType.Pattern,
            onSuccess = {
                askCode = false
                unlocked = true
            },
            onDismiss = { askCode = false },
        )
    }
}

@Composable
private fun UnlockDialog(appLock: AppLock, patternMode: Boolean, onSuccess: () -> Unit, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit(secret: String) {
        scope.launch {
            when (val r = appLock.verify(secret)) {
                VerifyResult.Success -> onSuccess()
                VerifyResult.Wrong -> {
                    error = tr("Неверный код")
                    pin = ""
                }
                is VerifyResult.LockedOut -> {
                    error = tr("Слишком много попыток. Повторите через {0} с", (r.remainingMs / 1000).toInt() + 1)
                    pin = ""
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(
                Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    tr(if (patternMode) "Нарисуйте графический ключ" else "Введите пин-код"),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                error?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                }
                if (patternMode) {
                    PatternPad(
                        onComplete = { secret ->
                            if (secret.split(",").size < 4) error = tr("Слишком короткий ключ") else submit(secret)
                        },
                        modifier = Modifier.size(260.dp),
                        isError = error != null,
                        onStart = { error = null },
                    )
                } else {
                    PinEntry(
                        value = pin,
                        onValueChange = {
                            pin = it
                            error = null
                        },
                        onSubmit = { submit(pin) },
                        isError = error != null,
                    )
                }
                TextButton(onClick = onDismiss) { Text(tr("Отмена")) }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Заметки к сообщениям
// ---------------------------------------------------------------------------------------------

/** Все личные заметки к сообщениям. Добавить заметку — долгое нажатие на сообщение → «Добавить заметку». */
@Composable
fun MessageNotesScreen(chats: ChatRepository, contentPadding: PaddingValues, onOpenChat: (Long) -> Unit) {
    val context = LocalContext.current
    val store = remember { MessageNotesStore.get(context) }
    val hiddenIds by HiddenChatsStore.get(context).ids.collectAsState()
    val allNotes by store.notes.collectAsState()
    val all by chats.chats.collectAsState()
    // Заметки из скрытых чатов здесь не показываем, чтобы не выдавать их названия.
    val notes = remember(allNotes, hiddenIds) { allNotes.filter { it.chatId !in hiddenIds } }

    SettingsPageColumn(contentPadding) {
        if (notes.isEmpty()) {
            SettingsFootnote(
                "Заметок пока нет. Нажмите на сообщение и удерживайте, затем выберите «Добавить заметку». " +
                    "Заметки видны только вам и хранятся на этом устройстве.",
            )
        } else {
            SectionLabel(tr("Заметки ({0})", notes.size))
            SettingGroup {
                notes.forEach { n ->
                    item {
                        val title = all.firstOrNull { it.id == n.chatId }?.title ?: tr("Чат {0}", n.chatId)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onOpenChat(n.chatId) }
                                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(n.text, style = MaterialTheme.typography.bodyLarge, maxLines = 4, overflow = TextOverflow.Ellipsis)
                                if (n.preview.isNotBlank()) {
                                    Text(
                                        n.preview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            IconButton(onClick = { store.remove(n.chatId, n.messageId) }) {
                                Icon(Icons.Filled.Close, contentDescription = tr("Удалить заметку"))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Автоответчик
// ---------------------------------------------------------------------------------------------

private val CooldownOptions = listOf(15, 60, 360, 1440)

private fun cooldownLabel(minutes: Int): String = when (minutes) {
    15 -> tr("15 минут")
    60 -> tr("1 час")
    360 -> tr("6 часов")
    1440 -> tr("24 часа")
    else -> tr("{0} мин", minutes)
}

/** Автоответчик: отвечает на сообщения в личных чатах заготовленным текстом, не чаще заданного интервала. */
@Composable
fun AutoReplyScreen(contentPadding: PaddingValues) {
    val context = LocalContext.current
    val store = remember { AutoReplyStore.get(context) }
    val p by store.state.collectAsState()
    var editText by remember { mutableStateOf(false) }
    var pickCooldown by remember { mutableStateOf(false) }

    SettingsPageColumn(contentPadding) {
        SectionLabel("Автоответчик")
        SettingGroup {
            item {
                SwitchRow(
                    "Автоответчик",
                    p.enabled,
                    { v -> store.update { it.copy(enabled = v) } },
                    subtitle = "Отвечать на входящие сообщения в личных чатах",
                    icon = Icons.AutoMirrored.Filled.Reply,
                )
            }
            item {
                SettingRow(
                    "Текст ответа",
                    subtitle = p.text,
                    icon = Icons.AutoMirrored.Filled.Reply,
                    onClick = { editText = true },
                )
            }
            item {
                SettingRow(
                    "Не чаще, чем раз в",
                    value = cooldownLabel(p.cooldownMinutes),
                    icon = Icons.AutoMirrored.Filled.Reply,
                    onClick = { pickCooldown = true },
                )
            }
            item {
                SwitchRow(
                    "Не отвечать в чатах без звука",
                    p.skipMuted,
                    { v -> store.update { it.copy(skipMuted = v) } },
                    icon = Icons.Filled.VisibilityOff,
                )
            }
        }
        SettingsFootnote(
            "Ответ уходит от вашего имени, пока Yougram запущен (в том числе в фоне). " +
                "Боты, группы, каналы и «Заметки» пропускаются; в каждый чат отвечает один раз за выбранный интервал.",
        )
    }

    if (editText) {
        EditDialog(
            title = "Текст ответа",
            labels = listOf("Сообщение"),
            initial = listOf(p.text),
            onConfirm = { v ->
                v.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }?.let { t -> store.update { it.copy(text = t) } }
                editText = false
            },
            onDismiss = { editText = false },
        )
    }
    if (pickCooldown) {
        ChoiceDialog(
            title = "Не чаще, чем раз в",
            options = CooldownOptions,
            selected = p.cooldownMinutes,
            label = { cooldownLabel(it) },
            onSelect = { v ->
                store.update { it.copy(cooldownMinutes = v) }
                pickCooldown = false
            },
            onDismiss = { pickCooldown = false },
        )
    }
}
