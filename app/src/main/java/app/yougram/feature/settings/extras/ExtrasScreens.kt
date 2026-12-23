@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.extras

import app.yougram.core.i18n.tr
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import app.yougram.feature.settings.component.HubSummaryCard
import app.yougram.feature.settings.component.HubTile
import app.yougram.feature.settings.component.HubTileGrid
import app.yougram.feature.settings.component.HubToggleCard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.yougram.core.settings.SettingsRepository
import app.yougram.core.settings.SpyPrefs
import app.yougram.feature.chat.data.MessageFilters
import app.yougram.feature.chat.data.SpyStore
import app.yougram.feature.settings.SettingsPage
import app.yougram.feature.settings.component.ConfirmDialog
import app.yougram.feature.settings.component.DotSlider
import app.yougram.feature.settings.component.EditDialog
import app.yougram.feature.settings.component.SectionLabel
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn
import app.yougram.feature.settings.component.SwitchRow
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Хаб «Настройки клиента»: сводка, плитки категорий с состоянием и дополнительные переключатели. */
@Composable
fun ExtrasScreen(settings: SettingsRepository, contentPadding: PaddingValues, onNavigate: (SettingsPage) -> Unit) {
    val ghost by settings.ghost.collectAsState()
    val filters by settings.filterPrefs.collectAsState()
    val spy by settings.spyPrefs.collectAsState()
    val inAppBrowser by settings.inAppBrowser.collectAsState()
    val localPremium by settings.localPremium.collectAsState()
    val spyOn = spy.saveDeleted || spy.saveEdits || spy.saveReadDate ||
            spy.saveLastOnline || spy.saveAttachments
    val activeCount = listOf(ghost.enabled, spyOn, filters.enabled).count { it }
    SettingsPageColumn(contentPadding) {
        HubSummaryCard(
            title = "Клиент Yougram",
            subtitle = tr("Активно функций: {0} из 3", activeCount),
            icon = Icons.Filled.AutoAwesome,
            polygon = MaterialShapes.Cookie12Sided,
            chips = listOf(
                "Призрак" to ghost.enabled,
                "Шпион" to spyOn,
                "Фильтры" to filters.enabled,
            ),
        )
        SectionLabel("Категории")
        HubTileGrid(
            listOf(
                HubTile(
                    "Режим призрака", "Не отправлять отметку «прочитано»",
                    Icons.Filled.VisibilityOff, MaterialShapes.Cookie9Sided,
                    onClick = { onNavigate(SettingsPage.Ghost) },
                    status = if (ghost.enabled) "Вкл" else "Выкл", active = ghost.enabled,
                ),
                HubTile(
                    "Шпион", "Удалённые сообщения, правки, вложения",
                    Icons.Filled.Visibility, MaterialShapes.Clover4Leaf,
                    onClick = { onNavigate(SettingsPage.Spy) },
                    status = if (spyOn) "Вкл" else "Выкл", active = spyOn,
                ),
                HubTile(
                    "Скрытые чаты", "Чаты вне общего списка, открываются по коду",
                    Icons.Filled.Lock, MaterialShapes.Pentagon,
                    onClick = { onNavigate(SettingsPage.HiddenChats) },
                ),
                HubTile(
                    "Заметки к сообщениям", "Личные пометки, которые видите только вы",
                    Icons.Filled.Edit, MaterialShapes.Flower,
                    onClick = { onNavigate(SettingsPage.MessageNotes) },
                ),
                HubTile(
                    "Автоответчик", "Автоматический ответ в личных чатах",
                    Icons.Filled.SmartToy, MaterialShapes.SoftBurst,
                    onClick = { onNavigate(SettingsPage.AutoReply) },
                ),
                HubTile(
                    "Фильтры", "Скрытие сообщений по словам и пользователям",
                    Icons.Filled.FilterList, MaterialShapes.Gem,
                    onClick = { onNavigate(SettingsPage.MessageFilters) },
                    status = if (filters.enabled) "Вкл" else "Выкл", active = filters.enabled,
                ),
            ),
        )
        SectionLabel("Дополнительно")
        SettingGroup {
            item {
                SwitchRow(
                    "Локальный Premium",
                    localPremium,
                    { v -> settings.setLocalPremium(v) },
                    subtitle = "Premium-статус и звезда в интерфейсе только на этом устройстве",
                    icon = Icons.Filled.Star,
                )
            }
            item {
                SwitchRow(
                    "Встроенный браузер",
                    inAppBrowser,
                    { v -> settings.setInAppBrowser(v) },
                    subtitle = "Ссылки из чатов открываются внутри Yougram, а не во внешнем браузере",
                    icon = Icons.Filled.Language,
                )
            }
        }
    }
}

@Composable
fun GhostModeScreen(settings: SettingsRepository, contentPadding: PaddingValues) {
    val ghost by settings.ghost.collectAsState()
    SettingsPageColumn(contentPadding) {
        HubToggleCard(
            title = "Режим призрака",
            subtitle = if (ghost.enabled) "Включён: сообщения остаются непрочитанными" else "Выключен",
            icon = Icons.Filled.VisibilityOff,
            polygon = MaterialShapes.Cookie9Sided,
            checked = ghost.enabled,
            onCheckedChange = { v -> settings.updateGhost { g -> g.copy(enabled = v) } },
        )
        SettingGroup {
            item {
                SwitchRow(
                    "Читать при действиях",
                    ghost.readOnAction,
                    { v -> settings.updateGhost { g -> g.copy(readOnAction = v) } },
                )
            }
        }
        SettingsFootnote(
            tr("Пока режим включён, открытие чата не помечает сообщения прочитанными. ") +
                    tr("С опцией «Читать при действиях» чат читается автоматически, когда вы сами отправляете сообщение.")
        )
    }
}

@Composable
fun SpyModeScreen(settings: SettingsRepository, spy: SpyStore, contentPadding: PaddingValues) {
    val p by settings.spyPrefs.collectAsState()
    val tw by settings.typingWatch.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editFolder by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) scope.launchToast(context, tr("База данных экспортирована")) {
            context.contentResolver.openOutputStream(uri)?.use { spy.exportTo(it) } ?: error("Нет доступа к файлу")
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launchToast(context, tr("База данных импортирована")) {
            context.contentResolver.openInputStream(uri)?.use { spy.importFrom(it) } ?: error("Нет доступа к файлу")
        }
    }

    SettingsPageColumn(contentPadding) {
        SectionLabel("Режим шпиона")
        SettingGroup {
            item { SwitchRow("Сохранять удалённые сообщения", p.saveDeleted, { v -> settings.updateSpy { s -> s.copy(saveDeleted = v) } }) }
            item { SwitchRow("Сохранять историю правок", p.saveEdits, { v -> settings.updateSpy { s -> s.copy(saveEdits = v) } }) }
            item { SwitchRow("Сохранять в чатах с ботами", p.saveInBots, { v -> settings.updateSpy { s -> s.copy(saveInBots = v) } }) }
            item { SwitchRow("Сохранять дату чтения", p.saveReadDate, { v -> settings.updateSpy { s -> s.copy(saveReadDate = v) } }) }
        }
        SettingsFootnote("Локально сохраняет данные о чтении сообщений. Будет использоваться, если Telegram не предоставит дату чтения.")
        SettingGroup {
            item { SwitchRow("Сохранять последний онлайн", p.saveLastOnline, { v -> settings.updateSpy { s -> s.copy(saveLastOnline = v) } }) }
        }
        SettingsFootnote(
            tr("Запоминает последний известный онлайн людей со скрытым последним посещением (по их сообщениям). ") +
                    tr("Вы увидите очень приблизительно, когда они были в сети в последний раз.")
        )
        SettingGroup {
            item { SwitchRow("Показывать, что делает собеседник", tw.enabled, { v -> settings.updateTypingWatch { t -> t.copy(enabled = v) } }) }
            item { SwitchRow("В личных чатах", tw.inPrivate, { v -> settings.updateTypingWatch { t -> t.copy(inPrivate = v) } }) }
        }
        SettingsFootnote(
            tr("Статус «печатает…», «записывает голосовое» и т. п. в шапке чата. Сам набираемый текст Telegram не передаёт. ") +
                    tr("В группах выбранных людей добавляйте через долгий тап по их сообщению → «Следить за набором».")
        )
        SettingGroup {
            item {
                SwitchRow(
                    "Сохранять вложения",
                    p.saveAttachments,
                    { v -> settings.updateSpy { s -> s.copy(saveAttachments = v) } },
                    subtitle = "Входящие файлы до 100 МБ",
                )
            }
            item { SwitchRow("Вложения из каналов", p.attachmentsChannels, { v -> settings.updateSpy { s -> s.copy(attachmentsChannels = v) } }) }
            item { SettingRow("Папка вложений", value = p.folderName, onClick = { editFolder = true }) }
        }
        SectionLabel("Максимальный размер папки")
        SettingGroup {
            item {
                SettingRow(
                    "Лимит",
                    subtitle = SpyPrefs.MAX_FOLDER_LABELS[p.maxFolderIndex],
                    below = {
                        DotSlider(
                            value = p.maxFolderIndex.toFloat(),
                            onValueChange = { v ->
                                val index = v.roundToInt().coerceIn(0, SpyPrefs.MAX_FOLDER_LABELS.lastIndex)
                                if (index != p.maxFolderIndex) settings.updateSpy { s -> s.copy(maxFolderIndex = index) }
                            },
                            valueRange = 0f..SpyPrefs.MAX_FOLDER_LABELS.lastIndex.toFloat(),
                            dots = SpyPrefs.MAX_FOLDER_LABELS.size - 2,
                        )
                    },
                )
            }
        }
        SettingsFootnote(
            tr("Если папка превысит лимит, самые старые вложения будут удалены с устройства. ") +
                    tr("Копии хранятся отдельно для каждого аккаунта в папке «{0}».", p.folderName)
        )
        SettingGroup {
            item { SettingRow("Экспорт базы данных", icon = Icons.Filled.Upload, onClick = { exportLauncher.launch("yougram-spy.db") }) }
            item { SettingRow("Импорт базы данных", icon = Icons.Filled.Download, onClick = { importLauncher.launch(arrayOf("*/*")) }) }
        }
        SettingGroup {
            item { SettingRow("Очистить", subtitle = "Удалить архив сообщений, правок и онлайна", icon = Icons.Filled.DeleteSweep, onClick = { confirmClear = true }) }
        }
    }

    if (editFolder) {
        EditDialog(
            title = "Папка вложений",
            labels = listOf("Название папки"),
            initial = listOf(p.folderName),
            onConfirm = { values ->
                settings.updateSpy { s -> s.copy(folderName = values[0].trim().takeUnless { it.isBlank() || it == "." || it == ".." } ?: SpyPrefs.DEFAULT_FOLDER) }
                editFolder = false
            },
            onDismiss = { editFolder = false },
        )
    }
    if (confirmClear) {
        ConfirmDialog(
            title = "Очистить архив?",
            text = "Сохранённые удалённые сообщения, история правок и время прочтения будут удалены. Скачанные вложения останутся.",
            confirmLabel = "Очистить",
            onConfirm = {
                confirmClear = false
                scope.launchToast(context, tr("Архив очищен")) { spy.clear() }
            },
            onDismiss = { confirmClear = false },
        )
    }
}

/** Выполняет [block] в IO и показывает тост об успехе или тексте ошибки. */
private fun CoroutineScope.launchToast(context: Context, success: String, block: () -> Unit) {
    launch {
        val error = withContext(Dispatchers.IO) { runCatching { block() }.exceptionOrNull() }
        Toast.makeText(context, error?.message?.let { tr("Ошибка: {0}", it) } ?: success, Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun MessageFiltersScreen(settings: SettingsRepository, contentPadding: PaddingValues, onNavigate: (SettingsPage) -> Unit) {
    val f by settings.filterPrefs.collectAsState()
    SettingsPageColumn(contentPadding) {
        HubToggleCard(
            title = "Фильтры",
            subtitle = if (f.enabled) "Включены" else "Выключены",
            icon = Icons.Filled.FilterList,
            polygon = MaterialShapes.Gem,
            checked = f.enabled,
            onCheckedChange = { v -> settings.updateFilters { x -> x.copy(enabled = v) } },
        )
        SectionLabel("Основные")
        SettingGroup {
            item { SwitchRow("Включить общие фильтры в чатах", f.sharedInChats, { v -> settings.updateFilters { x -> x.copy(sharedInChats = v) } }) }
            item { SwitchRow("Скрывать от пользователей в ЧС", f.hideBlocked, { v -> settings.updateFilters { x -> x.copy(hideBlocked = v) } }) }
        }
        SettingGroup {
            item {
                SettingRow(
                    "Общие фильтры",
                    subtitle = tr("{0} фильтров", f.patterns.size),
                    onClick = { onNavigate(SettingsPage.SharedFilters) },
                )
            }
            item {
                SettingRow(
                    "Теневой бан",
                    subtitle = tr("{0} пользователей", f.shadowBanned.size),
                    onClick = { onNavigate(SettingsPage.ShadowBan) },
                )
            }
        }
        SettingsFootnote("Сообщения скрываются только на этом устройстве: собеседник ничего не узнает, а в Telegram они остаются.")
    }
}

@Composable
fun SharedFiltersScreen(settings: SettingsRepository, contentPadding: PaddingValues) {
    val f by settings.filterPrefs.collectAsState()
    val context = LocalContext.current
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<String?>(null) }

    SettingsPageColumn(contentPadding) {
        SettingGroup {
            f.patterns.forEach { pattern ->
                item { SettingRow(pattern, subtitle = "Нажмите, чтобы удалить", onClick = { deleting = pattern }) }
            }
            item { SettingRow("Добавить фильтр", icon = Icons.Filled.Add, onClick = { adding = true }) }
        }
        SettingsFootnote(
            tr("Сообщения, содержащие слово или фразу (без учёта регистра), скрываются. ") +
                    tr("Регулярное выражение указывается в слэшах, например /https?:\\/\\/\\S+/. ") +
                    tr("Работает, если включены «Фильтры» и «Общие фильтры в чатах».")
        )
    }

    if (adding) {
        EditDialog(
            title = "Новый фильтр",
            labels = listOf("Слово, фраза или /regex/"),
            initial = listOf(""),
            onConfirm = { values ->
                val pattern = values[0].trim()
                if (MessageFilters.isValid(pattern)) {
                    settings.addPattern(pattern)
                    adding = false
                } else {
                    Toast.makeText(context, tr("Некорректное выражение"), Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { adding = false },
        )
    }
    deleting?.let { pattern ->
        ConfirmDialog(
            title = "Удалить фильтр?",
            text = pattern,
            confirmLabel = "Удалить",
            onConfirm = {
                settings.removePattern(pattern)
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
fun ShadowBanScreen(settings: SettingsRepository, contentPadding: PaddingValues) {
    val f by settings.filterPrefs.collectAsState()
    val context = LocalContext.current
    var adding by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<Long?>(null) }

    SettingsPageColumn(contentPadding) {
        SettingGroup {
            f.shadowBanned.forEach { user ->
                item {
                    SettingRow(
                        user.name.ifEmpty { "ID ${user.userId}" },
                        subtitle = tr("ID {0} · нажмите, чтобы убрать", user.userId),
                        onClick = { removing = user.userId },
                    )
                }
            }
            item { SettingRow("Добавить по ID", icon = Icons.Filled.Add, onClick = { adding = true }) }
        }
        SettingsFootnote(
            tr("Сообщения этих пользователей не показываются в чатах. ") +
                    tr("Быстрый способ: долгое нажатие на сообщение в чате → «Теневой бан».")
        )
    }

    if (adding) {
        EditDialog(
            title = "Теневой бан",
            labels = listOf("ID пользователя", "Имя (необязательно)"),
            initial = listOf("", ""),
            onConfirm = { values ->
                val id = values[0].trim().toLongOrNull()
                if (id != null && id > 0) {
                    settings.addShadowBan(id, values[1].trim())
                    adding = false
                } else {
                    Toast.makeText(context, tr("Введите числовой ID"), Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { adding = false },
        )
    }
    removing?.let { id ->
        ConfirmDialog(
            title = "Убрать из теневого бана?",
            text = "Сообщения пользователя снова будут видны.",
            confirmLabel = "Убрать",
            onConfirm = {
                settings.removeShadowBan(id)
                removing = null
            },
            onDismiss = { removing = null },
        )
    }
}