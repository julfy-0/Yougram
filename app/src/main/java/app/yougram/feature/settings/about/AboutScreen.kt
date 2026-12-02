package app.yougram.feature.settings.about

import app.yougram.core.i18n.tr
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build as AndroidBuild
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.toShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import app.yougram.core.ui.component.LinearWavyProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import app.yougram.feature.settings.component.HubSummaryCard
import app.yougram.feature.settings.component.HubTile
import app.yougram.feature.settings.component.HubTileGrid
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import app.yougram.core.i18n.Text
import app.yougram.core.ui.component.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import app.yougram.BuildConfig
import app.yougram.R
import app.yougram.core.telegram.getOrThrow
import app.yougram.feature.account.data.AccountManager
import app.yougram.feature.settings.SettingsPage
import app.yougram.feature.settings.component.SectionLabel
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.plugin.PluginApiVersion
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsPageColumn
import app.yougram.feature.settings.extras.PrimeEasterEgg
import app.yougram.feature.settings.telegram.openUrl
import app.yougram.ota.AppUpdater
import app.yougram.ota.UpdateState
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.dto.OptionValueString
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SOURCE_URL = "https://github.com/julfy-0/yougram"
private const val CHANNEL_URL = "https://t.me/yougramclient" // TODO: ссылка на официальный канал
private const val DISCORD_URL = "https://discord.gg/xzd2mpJWU" // TODO: ссылка-приглашение на Discord-сервер
private const val TIKTOK_URL = "https://www.tiktok.com/@julfiy0" // TODO: ссылка на аккаунт TikTok

private data class Credit(val name: String, val role: String, val userId: Long)

// TODO: впиши реальных людей и их Telegram ID (числовой id аккаунта)
private val credits = listOf(
    Credit("julfy", "Разработка", 5558165896L),
    Credit("Дизайнер", "Дизайн интерфейса", 5558165896L),
    Credit("Переводчик", "Локализация", 123456789L),
)

private enum class DebugConfirm { ResetSettings, ClearDatabase }

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AboutScreen(
    contentPadding: PaddingValues,
    updater: AppUpdater,
    client: TdlClient,
    accounts: AccountManager,
    onNavigate: (SettingsPage) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var showDebug by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<DebugConfirm?>(null) }
    val openDebug = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        showDebug = true
    }
    val update by updater.state.collectAsState()
    LaunchedEffect(Unit) { updater.check() }
    val tdlibVersion by produceState("…", client) {
        value = runCatching {
            (client.getOption(name = "version").getOrThrow() as? OptionValueString)?.value
        }.getOrNull() ?: "—"
    }
    val openUrl = { url: String ->
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            Toast.makeText(context, tr("Не удалось открыть ссылку"), Toast.LENGTH_SHORT).show()
        }
    }

    var taps by remember { mutableIntStateOf(0) }
    var lastTap by remember { mutableLongStateOf(0L) }
    var showPrime by remember { mutableStateOf(false) }

    SettingsPageColumn(contentPadding) {
        // Сводка о приложении (долгое нажатие — отладка)
        HubSummaryCard(
            title = "Yougram",
            subtitle = "Современный и быстрый клиент Telegram для Android",
            icon = Icons.Filled.Info,
            polygon = MaterialShapes.Cookie12Sided,
            chips = listOf(
                "v${BuildConfig.VERSION_NAME}" to true,
                "TDLib $tdlibVersion" to false,
                "API плагинов ${PluginApiVersion.CURRENT}" to false,
            ),
            modifier = Modifier.combinedClickable(onClick = {}, onLongClick = openDebug),
        )

        SectionLabel("Информация")
        SettingGroup {
            item {
                SettingRow(
                    title = "Версия Yougram",
                    subtitle = "Текущий релиз",
                    value = BuildConfig.VERSION_NAME,
                    icon = Icons.Filled.Info,
                )
            }
            item {
                SettingRow(
                    title = "Версия API",
                    subtitle = "Telegram API (TDLib)",
                    value = tdlibVersion,
                    icon = Icons.Filled.Info,
                )
            }
            item {
                SettingRow(
                    title = "Версия API плагинов",
                    subtitle = tr("Поддерживаются плагины {0}–{1}", PluginApiVersion.MIN, PluginApiVersion.CURRENT),
                    value = PluginApiVersion.CURRENT,
                    icon = Icons.Filled.Extension,
                )
            }
            item {
                SettingRow(
                    title = "Сборка",
                    subtitle = tr("Код версии: {0}", BuildConfig.VERSION_CODE),
                    value = "v${BuildConfig.VERSION_NAME}",
                    icon = Icons.Filled.Build,
                    onClick = {
                        val now = SystemClock.uptimeMillis()
                        // Серия тапов обрывается, если пауза больше 1.5 секунд.
                        taps = if (now - lastTap > 1500) 1 else taps + 1
                        lastTap = now
                        if (taps >= 5) {
                            taps = 0
                            showPrime = true
                        }
                    },
                )
            }
        }

        SectionLabel("Ссылки")
        SettingGroup {
            item {
                SettingRow(
                    title = "Вопросы о Telegram",
                    icon = Icons.Filled.QuestionMark,
                    onClick = { openUrl("https://telegram.org/faq") },
                )
            }
            item {
                SettingRow(
                    title = "Политика конфиденциальности",
                    icon = Icons.Filled.VerifiedUser,
                    onClick = { openUrl("https://telegram.org/privacy") },
                )
            }
        }

        SectionLabel("Проект")
        HubTileGrid(
            listOf(
                HubTile(
                    "Исходный код", "Открытый код на GitHub",
                    Icons.Filled.Code, MaterialShapes.Pentagon,
                    onClick = { openUrl(SOURCE_URL) },
                ),
                HubTile(
                    "Официальный канал", "Новости, опросы и релизы",
                    Icons.Filled.Campaign, MaterialShapes.SoftBurst,
                    onClick = { openUrl(CHANNEL_URL) },
                ),
                HubTile(
                    "Discord", "Сообщество и поддержка",
                    Icons.Filled.Forum, MaterialShapes.Flower,
                    onClick = { openUrl(DISCORD_URL) },
                ),
                HubTile(
                    "TikTok", "Видео и новости проекта",
                    Icons.Filled.MusicNote, MaterialShapes.Gem,
                    onClick = { openUrl(TIKTOK_URL) },
                ),
            ),
        )

        SectionLabel("Разработчики и благодарности")
        SettingGroup {
            credits.forEach { c ->
                item {
                    SettingRow(
                        title = c.name,
                        subtitle = c.role,
                        icon = Icons.Filled.Person,
                        onClick = { openUrl("tg://user?id=${c.userId}") },
                    )
                }
            }
            item {
                SettingRow(
                    title = "TDLib",
                    subtitle = "Telegram Database Library",
                    icon = Icons.Filled.Favorite,
                    onClick = { openUrl("https://core.telegram.org/tdlib") },
                )
            }
        }

    }

    if (showPrime) PrimeEasterEgg(onDismiss = { showPrime = false })

    if (showDebug) {
        val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDebug = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle() },
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                app.yougram.feature.settings.component.LocalExpressiveSettings provides true,
            ) {
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 16.dp),
                ) {
                    // Заголовок: фигура-плитка + крупный заголовок.
                    Row(
                        Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(56.dp)
                                .clip(MaterialShapes.Cookie9Sided.toShape())
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            androidx.compose.material3.Icon(
                                Icons.Filled.BugReport, null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(
                                "Отладка",
                                style = MaterialTheme.typography.headlineSmallEmphasized,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                "Инструменты для диагностики",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    SectionLabel("Диагностика")
                    SettingGroup {
                        item {
                            SettingRow(
                                title = "Экспорт логов",
                                subtitle = "Отправить разработчику при сбоях",
                                icon = Icons.Filled.Share,
                                onClick = {
                                    showDebug = false
                                    scope.launch {
                                        val uri = exportLogs(context, tdlibVersion)
                                        if (uri == null) {
                                            Toast.makeText(context, tr("Не удалось собрать логи"), Toast.LENGTH_SHORT).show()
                                        } else {
                                            val send = Intent(Intent.ACTION_SEND)
                                                .setType("text/plain")
                                                .putExtra(Intent.EXTRA_STREAM, uri)
                                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            context.startActivity(Intent.createChooser(send, "Экспорт логов").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                        }
                                    }
                                },
                            )
                        }
                        item {
                            SettingRow(
                                title = "Перезапустить приложение",
                                icon = Icons.Filled.RestartAlt,
                                onClick = { showDebug = false; accounts.restartApp() },
                            )
                        }
                    }
                    SectionLabel("Сброс")
                    SettingGroup {
                        item {
                            SettingRow(
                                title = "Сбросить настройки",
                                subtitle = "Тема, плашки, уведомления и т.д.",
                                icon = Icons.Filled.SettingsBackupRestore,
                                onClick = { showDebug = false; confirm = DebugConfirm.ResetSettings },
                            )
                        }
                        item {
                            SettingRow(
                                title = "Очистить внутреннюю базу данных",
                                subtitle = "Удалит кэш TDLib активного аккаунта",
                                icon = Icons.Filled.DeleteForever,
                                onClick = { showDebug = false; confirm = DebugConfirm.ClearDatabase },
                            )
                        }
                    }
                }
            }
        }
    }

    confirm?.let { action ->
        val (title, text) = when (action) {
            DebugConfirm.ResetSettings ->
                "Сбросить настройки?" to "Все настройки Yougram вернутся к значениям по умолчанию. Приложение перезапустится."
            DebugConfirm.ClearDatabase ->
                "Очистить базу данных?" to "Локальная база и файлы активного аккаунта будут удалены, потребуется войти заново. Приложение перезапустится."
        }
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(title) },
            text = { Text(text) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    when (action) {
                        DebugConfirm.ResetSettings -> {
                            context.getSharedPreferences("yougram_settings", Context.MODE_PRIVATE).edit().clear().commit()
                            accounts.restartApp()
                        }
                        DebugConfirm.ClearDatabase -> {
                            val id = accounts.activeAccountId.value
                            runCatching { File(context.filesDir, id).deleteRecursively() }
                            runCatching {
                                File(context.getExternalFilesDir(null) ?: context.filesDir, "${id}_files").deleteRecursively()
                            }
                            accounts.restartApp()
                        }
                    }
                }) { Text("Подтвердить") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Отмена") } },
        )
    }
}

/** Собирает logcat приложения в файл в cache/logs и отдаёт content:// Uri для шаринга. */
private suspend fun exportLogs(context: Context, tdlibVersion: String): android.net.Uri? =
    withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "logs").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, "yougram_log_${System.currentTimeMillis()}.txt")
            val proc = ProcessBuilder("logcat", "-d", "-v", "threadtime").redirectErrorStream(true).start()
            file.bufferedWriter().use { w ->
                w.appendLine("Yougram ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}), TDLib $tdlibVersion")
                w.appendLine("Android ${AndroidBuild.VERSION.RELEASE} (API ${AndroidBuild.VERSION.SDK_INT}), ${AndroidBuild.MANUFACTURER} ${AndroidBuild.MODEL}")
                w.appendLine("----")
                proc.inputStream.bufferedReader().copyTo(w)
            }
            proc.waitFor()
            FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        }.getOrNull()
    }