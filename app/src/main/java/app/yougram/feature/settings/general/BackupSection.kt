package app.yougram.feature.settings.general

import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import app.yougram.core.i18n.Text
import app.yougram.core.cloud.LocalPhotoBannerRepository
import app.yougram.feature.settings.component.SwitchRow
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.yougram.core.cloud.LocalYougramCloud
import app.yougram.core.settings.AutoBackup
import app.yougram.core.settings.SettingsBackup
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Save
import androidx.compose.runtime.LaunchedEffect
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import kotlinx.coroutines.launch

private enum class CloudAction { Upload, Restore }

/** «Резервная копия»: в файл / из файла и на сервер Yougram Cloud / с сервера. */
@Composable
fun BackupSection() {
    val context = LocalContext.current
    val cloud = LocalYougramCloud.current
    val photos = LocalPhotoBannerRepository.current
    val showPhotos = photos?.showPhotos?.collectAsState()?.value == true
    var pending by remember(cloud) { mutableStateOf<CloudAction?>(null) }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    fun launchTask(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try { block() } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { toast("Ошибка: ${e.message}") } finally { busy = false }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) launchTask {
            context.contentResolver.openOutputStream(uri)!!.use { SettingsBackup.export(context, it) }
            toast("Настройки сохранены")
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) launchTask {
            context.contentResolver.openInputStream(uri)!!.use { SettingsBackup.import(context, it) }.getOrThrow()
            SettingsBackup.restart(context)
        }
    }

    ExpressiveSectionHeader("Резервная копия настроек")
    SettingGroup {
        item {
            SettingRow("Сохранить в файл", icon = Icons.Filled.FileDownload,
                onClick = { exportLauncher.launch("yougram-settings.zip") })
        }
        item {
            SettingRow("Загрузить из файла", icon = Icons.Filled.FileUpload,
                subtitle = "Текущие настройки заменятся, приложение перезапустится",
                onClick = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream")) })
        }
    }
    AutoBackupGroup(context, ::toast, ::launchTask, busy)
    if (cloud == null) return

    ExpressiveSectionHeader("Yougram Cloud")
    SettingGroup {
        item {
            SettingRow("Сохранить в облако", icon = Icons.Filled.CloudUpload,
                subtitle = if (busy) "Подождите…" else "Оформление и навигация",
                onClick = { if (!busy) pending = CloudAction.Upload })
        }
        item {
            SettingRow("Восстановить из облака", icon = Icons.Filled.CloudDownload,
                subtitle = "После восстановления Yougram перезапустится",
                onClick = { if (!busy) pending = CloudAction.Restore })
        }
        if (photos != null) {
            item {
                SwitchRow("Фотобаннеры в профилях", showPhotos, photos::setShowPhotos,
                    subtitle = "При открытии профиля с фотобаннером сервер получит ID этого профиля",
                    icon = Icons.Filled.CloudDownload)
            }
        }
    }

    pending?.let { action ->
        val upload = action == CloudAction.Upload
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(if (upload) "Сохранить в Yougram Cloud?" else "Восстановить из Yougram Cloud?") },
            text = {
                Text(if (upload)
                    "Сервер получит ваш Telegram ID и настройки оформления и навигации. Копия заменит предыдущую. Доступ по ID без пароля. Чаты, файлы, ключи и данные прокси не входят в копию."
                else
                    "Сервер получит ваш Telegram ID. Копия доступна по ID без пароля. Она заменит настройки оформления и навигации, затем Yougram перезапустится.")
            },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    launchTask {
                        if (upload) {
                            cloud.uploadSettings()
                            toast("Копия сохранена в Yougram Cloud")
                        } else {
                            cloud.restoreSettings().getOrThrow()
                            SettingsBackup.restart(context)
                        }
                    }
                }) { Text(if (upload) "Сохранить" else "Восстановить") }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Отмена") } },
        )
    }
}

/** «Автокопия»: включение, папка, список последних копий и восстановление из них. */
@Composable
private fun AutoBackupGroup(
    context: android.content.Context,
    toast: (String) -> Unit,
    launchTask: (suspend () -> Unit) -> Unit,
    busy: Boolean,
) {
    val state by AutoBackup.state.collectAsState()
    var entries by remember { mutableStateOf<List<AutoBackup.Entry>>(emptyList()) }
    var pickEntry by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<AutoBackup.Entry?>(null) }
    LaunchedEffect(state.last, state.folder) {
        AutoBackup.load(context)
        entries = AutoBackup.list(context)
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) AutoBackup.setFolder(context, uri)
    }
    val fmt = remember { java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.getDefault()) }

    ExpressiveSectionHeader("Автокопия")
    SettingGroup {
        item {
            SwitchRow("Автокопия настроек", state.enabled, { AutoBackup.setEnabled(context, it) },
                subtitle = if (state.last > 0L) "Последняя: " + fmt.format(java.util.Date(state.last)) else "Копия появится после первого изменения настроек",
                icon = Icons.Filled.History)
        }
        item {
            val name = state.folder?.let { android.net.Uri.parse(it).lastPathSegment?.substringAfterLast(':')?.ifBlank { null } }
            SettingRow("Папка для копий", icon = Icons.Filled.Folder,
                subtitle = name ?: "Папка приложения (удалится вместе с приложением)",
                onClick = { folderPicker.launch(null) })
        }
        if (state.folder != null) {
            item { SettingRow("Вернуть папку приложения", onClick = { AutoBackup.setFolder(context, null) }) }
        }
        item {
            SettingRow("Сохранить копию сейчас", icon = Icons.Filled.Save,
                onClick = { launchTask { toast(if (AutoBackup.backupNow(context)) "Копия сохранена" else "Не удалось сохранить копию") } })
        }
        item {
            SettingRow("Восстановить из автокопии", icon = Icons.Filled.FileUpload,
                subtitle = if (entries.isEmpty()) "Копий пока нет" else "Доступно копий: ${entries.size}",
                onClick = { if (!busy && entries.isNotEmpty()) pickEntry = true })
        }
        item {
            SwitchRow("Дублировать в Yougram Cloud", state.cloud, { AutoBackup.setCloud(context, it) },
                subtitle = "Сервер получит ваш Telegram ID и настройки оформления",
                icon = Icons.Filled.CloudUpload)
        }
    }

    if (pickEntry) {
        AlertDialog(
            onDismissRequest = { pickEntry = false },
            title = { Text("Выберите копию") },
            text = {
                androidx.compose.foundation.layout.Column {
                    entries.take(5).forEach { e ->
                        TextButton(onClick = { pickEntry = false; confirm = e }) {
                            Text(fmt.format(java.util.Date(e.time)) + "  ·  " + (e.size / 1024) + " КБ")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { pickEntry = false }) { Text("Отмена") } },
        )
    }
    confirm?.let { entry ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Восстановить настройки?") },
            text = { Text("Текущие настройки заменятся копией от " + fmt.format(java.util.Date(entry.time)) + ", приложение перезапустится.") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    launchTask {
                        AutoBackup.restore(context, entry).getOrThrow()
                        SettingsBackup.restart(context)
                    }
                }) { Text("Восстановить") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Отмена") } },
        )
    }
}
