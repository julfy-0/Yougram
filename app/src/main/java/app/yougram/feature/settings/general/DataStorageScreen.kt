@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.general

import android.net.TrafficStats
import android.os.Process
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.settings.SettingsRepository
import app.yougram.core.ui.component.TextButton
import app.yougram.feature.auth.ui.ProxyManagerDialog
import app.yougram.feature.settings.SettingsDetailsViewModel
import app.yougram.feature.settings.component.DangerButton
import app.yougram.feature.settings.component.ExpressiveChoiceSheet
import app.yougram.feature.settings.component.ExpressiveConfirmDialog
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.HubSummaryCard
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn
import app.yougram.feature.settings.component.SwitchRow
import app.yougram.feature.settings.component.ToneBadge
import app.yougram.feature.settings.component.segmentShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val CallsSavingOptions = listOf("Никогда", "Только в роуминге", "Всегда")

private enum class DataDialog { ClearCache, LightDatabase, ResetAutoDownload, CallsSaving, Proxy, Drafts, StorageWarn, StorageCap, CacheLimit, CacheTtl, Breakdown }

private const val GB = 1L shl 30

/** Варианты порога предупреждения, байт (0 — не предупреждать). */
private val WarnOptions = listOf(0L, 1 * GB, 2 * GB, 3 * GB, 5 * GB, 10 * GB, 20 * GB)

/** Варианты лимита автозагрузки, байт (0 — без лимита). */
private val CapOptions = listOf(0L, 2 * GB, 5 * GB, 10 * GB, 20 * GB, 50 * GB)

private fun gbLabel(bytes: Long, zero: String) = if (bytes <= 0L) zero else tr("{0} ГБ", bytes / GB)

private fun yesNo(value: Boolean) = if (value) "Да" else "Нет"

private fun appTrafficBytes(): Long {
    val rx = TrafficStats.getUidRxBytes(Process.myUid())
    val tx = TrafficStats.getUidTxBytes(Process.myUid())
    val unsupported = TrafficStats.UNSUPPORTED.toLong()
    return (if (rx == unsupported) 0L else rx) + (if (tx == unsupported) 0L else tx)
}

@Composable
fun DataStorageScreen(viewModel: SettingsDetailsViewModel, settings: SettingsRepository, contentPadding: PaddingValues) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val prefs by settings.dataPrefs.collectAsState()
    val proxies by settings.proxies.collectAsState()
    val activeProxyId by settings.activeProxyId.collectAsState()
    var traffic by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        viewModel.loadStorage()
        traffic = appTrafficBytes()
    }
    var dialog by remember { mutableStateOf<DataDialog?>(null) }
    fun showCache() {
        if (!state.clearingCache) {
            viewModel.loadCacheSizes()
            dialog = DataDialog.ClearCache
        }
    }
    val storage = state.storage
    fun size(bytes: Long) = Formatter.formatFileSize(context, bytes)

    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SettingsPageColumn(contentPadding) {
            HubSummaryCard(
                title = storage?.let { size(it.filesBytes + it.databaseBytes) } ?: "…",
                subtitle = "Файлы и база текущего аккаунта",
                icon = Icons.Filled.PieChart,
                polygon = MaterialShapes.Cookie9Sided,
                chips = if (storage != null) {
                    listOf(
                        tr("Файлы · {0}", size(storage.filesBytes)) to true,
                        tr("База · {0}", size(storage.databaseBytes)) to true,
                    )
                } else emptyList(),
            )

            ExpressiveSectionHeader("Использование сети и кэша")
            SettingGroup {
                item { SettingRow("Использование памяти", subtitle = "Нажмите, чтобы увидеть, что занимает место", icon = Icons.Filled.Storage, value = storage?.let { size(it.filesBytes + it.databaseBytes) } ?: "…", onClick = { dialog = DataDialog.Breakdown }) }
                item { SettingRow("Использование трафика", icon = Icons.Filled.BarChart, value = size(traffic)) }
                item {
                    SettingRow(
                        "База Telegram",
                        subtitle = "Зашифрована на этом устройстве. Загруженные медиафайлы хранятся отдельно.",
                        icon = Icons.Filled.Lock,
                    )
                }
            }
            if (state.clearingCache) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                SettingsFootnote("Очищаем кэш…")
            } else {
                DangerButton("Очистить кэш", Icons.Filled.Delete, onClick = ::showCache)
                SettingsFootnote("Можно выбрать категории файлов. Переписки и вход в аккаунт сохранятся.")
            }

            ExpressiveSectionHeader("Лимиты памяти")
            SettingGroup {
                item {
                    SwitchRow(
                        "Лёгкая база",
                        prefs.lightDatabase,
                        { enable ->
                            if (enable) dialog = DataDialog.LightDatabase
                            else settings.updateDataPrefs { it.copy(lightDatabase = false) }
                        },
                        subtitle = "Загружать историю с сервера после перезапуска. Секретные чаты могут потерять историю.",
                    )
                }
                item {
                    SettingRow(
                        "Размер кэша",
                        subtitle = "При заполнении удалять старые копии медиа этого аккаунта",
                        icon = Icons.Filled.Storage,
                        value = gbLabel(prefs.cacheLimitBytes, "Без лимита"),
                        onClick = { dialog = DataDialog.CacheLimit },
                    )
                }
                item {
                    SettingRow(
                        "Автоочистка кэша",
                        subtitle = "Удалять файлы, которые давно не открывали. Проверяется и при работе приложения",
                        icon = Icons.Filled.Timer,
                        value = if (prefs.cacheTtlDays <= 0) "Выкл." else tr("{0} дн.", prefs.cacheTtlDays),
                        onClick = { dialog = DataDialog.CacheTtl },
                    )
                }
                item {
                    SettingRow(
                        "Предупреждать при занятой памяти",
                        subtitle = "Покажем уведомление с кнопкой очистки кэша",
                        icon = Icons.Filled.Warning,
                        value = gbLabel(prefs.storageWarnBytes, "Выкл."),
                        onClick = { dialog = DataDialog.StorageWarn },
                    )
                }
                item {
                    SettingRow(
                        "Лимит автозагрузки",
                        subtitle = "Выше этого объёма ничего не скачивается само",
                        icon = Icons.Filled.CloudDownload,
                        value = gbLabel(prefs.autoDownloadCapBytes, "Без лимита"),
                        onClick = { dialog = DataDialog.StorageCap },
                    )
                }
            }
            SettingsFootnote("Размер кэша относится к медиа, которые можно скачать снова. Базы и сохранённые копии учитываются отдельно. Ручная загрузка доступна всегда. Новые файлы защищены от автоочистки 10 минут, поэтому размер может временно превысить лимит.")

            ExpressiveSectionHeader("Автозагрузка медиа")
            SettingGroup {
                item { SwitchRow("Через мобильную сеть", prefs.autoMobile, { v -> settings.updateDataPrefs { it.copy(autoMobile = v) } }, subtitle = "Медиа до 15 МБ") }
                item { SwitchRow("Через сети Wi-Fi", prefs.autoWifi, { v -> settings.updateDataPrefs { it.copy(autoWifi = v) } }, subtitle = "Медиа до 15 МБ") }
                item { SwitchRow("В роуминге", prefs.autoRoaming, { v -> settings.updateDataPrefs { it.copy(autoRoaming = v) } }, subtitle = "Медиа до 15 МБ") }
                item { SettingRow("Сбросить настройки", subtitle = "Вернуть значения по умолчанию", icon = Icons.Filled.Restore, onClick = { dialog = DataDialog.ResetAutoDownload }) }
            }

            ExpressiveSectionHeader("Сохранять в галерее")
            SettingGroup {
                item { SwitchRow("Личные чаты", prefs.saveToGalleryPrivate, { v -> settings.updateDataPrefs { it.copy(saveToGalleryPrivate = v) } }, subtitle = yesNo(prefs.saveToGalleryPrivate), icon = Icons.Filled.Person) }
                item { SwitchRow("Группы", prefs.saveToGalleryGroups, { v -> settings.updateDataPrefs { it.copy(saveToGalleryGroups = v) } }, subtitle = yesNo(prefs.saveToGalleryGroups), icon = Icons.Filled.Groups) }
                item { SwitchRow("Каналы", prefs.saveToGalleryChannels, { v -> settings.updateDataPrefs { it.copy(saveToGalleryChannels = v) } }, subtitle = yesNo(prefs.saveToGalleryChannels), icon = Icons.Filled.Campaign) }
            }

            ExpressiveSectionHeader("Стриминг")
            SettingGroup {
                item { SwitchRow("Стриминг аудиофайлов и видео", prefs.streamMedia, { v -> settings.updateDataPrefs { it.copy(streamMedia = v) } }, icon = Icons.Filled.PlayCircle) }
                item { SwitchRow("Stream MKV Videos β", prefs.streamMkv, { v -> settings.updateDataPrefs { it.copy(streamMkv = v) } }) }
                item { SwitchRow("Stream ALL Videos β", prefs.streamAll, { v -> settings.updateDataPrefs { it.copy(streamAll = v) } }) }
            }
            SettingsFootnote("Когда это возможно, приложение будет воспроизводить видеозаписи и музыку, не дожидаясь завершения загрузки.")

            ExpressiveSectionHeader("Звонки")
            SettingGroup {
                item {
                    SettingRow(
                        "Экономия трафика",
                        icon = Icons.Filled.Call,
                        value = CallsSavingOptions.getOrElse(prefs.callsDataSaving) { CallsSavingOptions[1] },
                        onClick = { dialog = DataDialog.CallsSaving },
                    )
                }
            }

            ExpressiveSectionHeader("Прокси")
            SettingGroup {
                item {
                    SettingRow(
                        "Прокси-серверы",
                        icon = Icons.Filled.VpnKey,
                        value = proxies.firstOrNull { it.id == activeProxyId }?.title
                            ?: if (proxies.isEmpty()) null else tr("Выключен · сохранено: {0}", proxies.size),
                        onClick = { dialog = DataDialog.Proxy },
                    )
                }
            }

            BackupSection()

            DangerButton("Удалить черновики", Icons.Filled.Delete, onClick = { dialog = DataDialog.Drafts })
        }

        when (dialog) {
            DataDialog.ClearCache -> ClearCacheDialog(
                sizes = state.cacheSizes,
                formatSize = { size(it) },
                onConfirm = { categories ->
                    viewModel.clearCache(categories)
                    dialog = null
                },
                onDismiss = { dialog = null },
            )
            DataDialog.StorageWarn -> ExpressiveChoiceSheet(
                icon = Icons.Filled.Warning,
                title = "Предупреждать при",
                options = WarnOptions,
                selected = prefs.storageWarnBytes,
                label = { gbLabel(it, "Не предупреждать") },
                onSelect = { v ->
                    settings.updateDataPrefs { it.copy(storageWarnBytes = v) }
                    dialog = null
                },
                onDismiss = { dialog = null },
            )
            DataDialog.Breakdown -> StorageBreakdownDialog(::size, ::showCache) { dialog = null }
            DataDialog.CacheTtl -> ExpressiveChoiceSheet(
                icon = Icons.Filled.Timer,
                title = "Автоочистка кэша",
                options = listOf(0, 3, 7, 30),
                selected = prefs.cacheTtlDays,
                label = { if (it <= 0) "Выключена" else tr("Старше {0} дн.", it) },
                onSelect = { v ->
                    settings.updateDataPrefs { it.copy(cacheTtlDays = v) }
                    dialog = null
                },
                onDismiss = { dialog = null },
            )
            DataDialog.CacheLimit -> ExpressiveChoiceSheet(
                icon = Icons.Filled.Storage,
                title = "Размер кэша",
                options = listOf(1 * GB, 2 * GB, 5 * GB, 10 * GB, 20 * GB, 0L),
                selected = prefs.cacheLimitBytes,
                label = { gbLabel(it, "Без лимита") },
                onSelect = { v ->
                    settings.updateDataPrefs { it.copy(cacheLimitBytes = v) }
                    dialog = null
                },
                onDismiss = { dialog = null },
            )
            DataDialog.StorageCap -> ExpressiveChoiceSheet(
                icon = Icons.Filled.CloudDownload,
                title = "Лимит автозагрузки",
                options = CapOptions,
                selected = prefs.autoDownloadCapBytes,
                label = { gbLabel(it, "Без лимита") },
                onSelect = { v ->
                    settings.updateDataPrefs { it.copy(autoDownloadCapBytes = v) }
                    dialog = null
                },
                onDismiss = { dialog = null },
            )
            DataDialog.CallsSaving -> ExpressiveChoiceSheet(
                icon = Icons.Filled.Call,
                title = "Экономия трафика",
                options = CallsSavingOptions.indices.toList(),
                selected = prefs.callsDataSaving,
                label = { CallsSavingOptions[it] },
                onSelect = { v ->
                    settings.updateDataPrefs { it.copy(callsDataSaving = v) }
                    dialog = null
                },
                onDismiss = { dialog = null },
            )
            DataDialog.LightDatabase -> ExpressiveConfirmDialog(
                icon = Icons.Filled.Storage,
                title = "Включить лёгкую базу?",
                text = "После перезапуска приложение перестанет хранить историю сообщений на устройстве. Историю секретных чатов нельзя восстановить с сервера. Если она нужна, оставьте этот режим выключенным.",
                confirmLabel = "Включить",
                destructive = true,
                onConfirm = {
                    settings.updateDataPrefs { it.copy(lightDatabase = true) }
                    dialog = null
                },
                onDismiss = { dialog = null },
            )
            DataDialog.ResetAutoDownload -> ExpressiveConfirmDialog(
                icon = Icons.Filled.Restore,
                title = "Сбросить настройки?",
                text = "Параметры автозагрузки медиа вернутся к значениям по умолчанию.",
                confirmLabel = "Сбросить",
                destructive = false,
                onConfirm = {
                    settings.updateDataPrefs { it.copy(autoMobile = true, autoWifi = true, autoRoaming = true, storageWarnBytes = 5L shl 30, autoDownloadCapBytes = 10L shl 30) }
                    dialog = null
                },
                onDismiss = { dialog = null },
            )
            DataDialog.Proxy -> ProxyManagerDialog(
                proxies = proxies,
                activeId = activeProxyId,
                onSelect = settings::selectProxy,
                onSave = settings::saveProxy,
                onDelete = settings::deleteProxy,
                onDismiss = { dialog = null },
            )
            DataDialog.Drafts -> ExpressiveConfirmDialog(
                icon = Icons.Filled.Delete,
                title = "Удалить черновики?",
                text = "Все несохранённые черновики сообщений будут удалены.",
                confirmLabel = "Удалить",
                onConfirm = {
                    Toast.makeText(context, tr("Удаление черновиков появится после интеграции с TDLib"), Toast.LENGTH_SHORT).show()
                    dialog = null
                },
                onDismiss = { dialog = null },
            )
            null -> Unit
        }
    }
}

/** Разбивка памяти приложения по папкам: помогает понять, что именно занимает место. */
@Composable
private fun StorageBreakdownDialog(formatSize: (Long) -> String, onClear: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val rows by produceState<List<Pair<String, Long>>?>(null) {
        value = withContext(Dispatchers.IO) {
            fun walk(f: java.io.File): Long =
                if (f.isFile) f.length() else f.listFiles().orEmpty().sumOf { walk(it) }
            val out = mutableListOf<Pair<String, Long>>()
            fun add(label: String, f: java.io.File?) {
                if (f != null && f.exists()) out += label to walk(f)
            }
            // Внутренняя память: база Telegram, модель ИИ, настройки.
            context.filesDir.listFiles().orEmpty().forEach { f ->
                // Папку аккаунта TDLib раскладываем по файлам (db.sqlite, журнал, binlog): видно, что именно растёт.
                val kids = if (f.isDirectory && (f.name == "tdlib" || f.name.startsWith("account_"))) f.listFiles().orEmpty() else emptyArray()
                if (kids.isEmpty()) add("Внутренняя: ${f.name}", f)
                else kids.forEach { add("Внутренняя: ${f.name}/${it.name}", it) }
            }
            add("Базы приложения", context.getDatabasePath("db").parentFile)
            add("Внешний кэш", context.externalCacheDir)
            add("Кэш приложения", context.cacheDir)
            add("Кэш кода", context.codeCacheDir)
            // Файлы на «внешней» части памяти приложения; папки аккаунтов раскладываем по типам.
            context.getExternalFilesDir(null)?.listFiles().orEmpty().forEach { dir ->
                if (dir.isDirectory && dir.name.endsWith("_files")) {
                    dir.listFiles().orEmpty().forEach { add("${dir.name}/${it.name}", it) }
                } else add("Файлы: ${dir.name}", dir)
            }
            out.filter { it.second > 0 }.sortedByDescending { it.second }.take(14)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        icon = {
            ToneBadge(
                polygon = MaterialShapes.Cookie9Sided,
                icon = Icons.Filled.Storage,
                container = scheme.primaryContainer,
                content = scheme.onPrimaryContainer,
                size = 64.dp,
                iconSize = 30.dp,
            )
        },
        title = { Text("Что занимает место", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
        text = {
            val list = rows
            if (list == null) {
                Text("Считаем…", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            } else if (list.isEmpty()) {
                Text("Данных нет", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            } else {
                val max = list.maxOf { it.second }.coerceAtLeast(1L).toFloat()
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    list.forEachIndexed { index, (name, bytes) ->
                        Surface(
                            shape = segmentShape(index, list.size),
                            color = scheme.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        name,
                                        Modifier.weight(1f).padding(end = 12.dp),
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Surface(shape = CircleShape, color = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer) {
                                        Text(
                                            formatSize(bytes),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { bytes / max },
                                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClear) { Text("Очистить кэш") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } },
    )
}
