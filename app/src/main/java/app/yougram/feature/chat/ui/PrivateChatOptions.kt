package app.yougram.feature.chat.ui

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import app.yougram.core.i18n.UiText as Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.yougram.core.i18n.tr
import app.yougram.core.telegram.getOrThrow
import app.yougram.core.ui.SecureWindowEffect
import app.yougram.core.ui.wallpaper.*
import app.yougram.feature.chat.data.SecretState
import dev.g000sha256.tdl.dto.Background
import dev.g000sha256.tdl.dto.BackgroundTypeChatTheme
import dev.g000sha256.tdl.dto.BackgroundTypeWallpaper
import dev.g000sha256.tdl.dto.BackgroundTypePattern
import dev.g000sha256.tdl.dto.BackgroundTypeFill
import dev.g000sha256.tdl.dto.BackgroundFillGradient
import dev.g000sha256.tdl.dto.BackgroundFillFreeformGradient
import dev.g000sha256.tdl.dto.BackgroundFillSolid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.File

internal data class SecretInfo(val user: Long? = null, val id: Int? = null, val status: SecretState? = null) {
    val canAct get() = user != null || (id != null && status != SecretState.Closed)
    val label get() = when (status) {
        SecretState.Pending -> tr("Ожидание обмена ключами")
        SecretState.Ready -> tr("Секретный чат")
        SecretState.Closed -> tr("Секретный чат закрыт")
        null -> null
    }
}

@Composable
internal fun rememberSecretInfo(vm: ChatViewModel, state: ChatUiState): SecretInfo {
    var info by remember(vm) { mutableStateOf(SecretInfo()) }
    LaunchedEffect(vm, state.loading, state.isSecret) {
        if (state.loading) return@LaunchedEffect
        try {
            if (state.isSecret) info = SecretInfo(id = vm.actions.secretId(vm.chatId))
            else if (vm.chatId > 0) info = SecretInfo(user = vm.actions.privatePeer(vm.chatId))
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { info = SecretInfo() }
    }
    if (!state.isSecret) return info
    val current by vm.actions.secrets.collectAsState()
    return info.copy(status = info.id?.let(current::get) ?: SecretState.Pending)
}

@Composable
internal fun SecretDialog(vm: ChatViewModel, info: SecretInfo, open: (Long) -> Unit, close: () -> Unit) {
    val scope = rememberCoroutineScope()
    var working by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val start = info.user != null
    AlertDialog(
        onDismissRequest = { if (!working) close() },
        title = { Text(tr(if (start) "Начать секретный чат?" else "Закрыть секретный чат?")) },
        text = {
            Text(tr(when {
                failed -> "Не удалось изменить состояние секретного чата"
                start -> "Собеседник получит приглашение. Переписка будет доступна только на устройствах, где начат чат."
                else -> "Продолжить эту переписку после закрытия будет нельзя."
            }))
        },
        confirmButton = {
            TextButton(enabled = !working && info.canAct, onClick = {
                working = true
                scope.launch {
                    try {
                        val api = vm.actions.client
                        if (info.user != null) {
                            val chat = api.createNewSecretChat(info.user).getOrThrow()
                            close()
                            open(chat.id)
                        } else {
                            val id = requireNotNull(info.id)
                            api.closeSecretChat(id).getOrThrow()
                            vm.actions.secretChanged(api.getSecretChat(id).getOrThrow())
                            close()
                        }
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { failed = true }
                    finally { working = false }
                }
            }) { Text(tr(if (start) "Начать" else "Закрыть чат")) }
        },
        dismissButton = { TextButton(enabled = !working, onClick = close) { Text(tr("Отмена")) } },
    )
}

@Composable
internal fun ChatWallpaperOptions(vm: ChatViewModel, store: WallpaperStore, close: () -> Unit) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        SecureWindowEffect()
        Surface(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalWallpaperStore provides store) {
                WallpaperScreen(extra = { AccountWallpapers(vm, store) }, onBack = close)
            }
        }
    }
}

@Composable
private fun AccountWallpapers(vm: ChatViewModel, store: WallpaperStore) {
    val scope = rememberCoroutineScope()
    val config by store.config.collectAsState()
    val dark = MaterialTheme.colorScheme.surface.luminance() < .5f
    val themes by vm.actions.themes.collectAsState()
    var walls by remember { mutableStateOf(emptyList<Background>()) }
    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf(false) }
    LaunchedEffect(vm, dark) {
        try {
            walls = vm.actions.client.getInstalledBackgrounds(dark).getOrThrow().backgrounds
                .filter { it.type !is BackgroundTypeChatTheme }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { problem = true }
    }
    fun choose(background: Background?, accent: Int) {
        if (busy) return
        busy = true
        problem = false
        scope.launch {
            try {
                val type = background?.type
                if (type is BackgroundTypeWallpaper) {
                    val file = requireNotNull(background.document).document
                    val path = vm.actions.client.downloadFile(file.id, 16, 0L, 0L, true).getOrThrow().local
                    check(path.isDownloadingCompleted && path.path.isNotBlank())
                    store.setPhoto(Uri.fromFile(File(path.path)))
                    store.update { it.copy(chatAccent = accent) }
                } else {
                    val fill = when (type) {
                        is BackgroundTypeFill -> type.fill
                        is BackgroundTypePattern -> type.fill
                        else -> null
                    }
                    val colors = when (fill) {
                        is BackgroundFillSolid -> listOf(fill.color)
                        is BackgroundFillGradient -> listOf(fill.topColor, fill.bottomColor)
                        is BackgroundFillFreeformGradient -> fill.colors.toList()
                        else -> emptyList()
                    }
                    store.update { current ->
                        if (colors.isEmpty()) current.copy(chatAccent = accent)
                        else current.copy(kind = if (type is BackgroundTypePattern) WallpaperKind.Pattern else WallpaperKind.Preset,
                            customColors = colors.map { it or 0xff000000.toInt() }, presetId = CustomPresetId,
                            gradientType = GradientType.Linear, gradientAngle = ((fill as? BackgroundFillGradient)?.rotationAngle ?: 45) + 90f,
                            patternIntensity = kotlin.math.abs((type as? BackgroundTypePattern)?.intensity ?: 28).coerceIn(0, 100) / 200f,
                            chatAccent = accent)
                    }
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { problem = true }
            finally { busy = false }
        }
    }
    Text(tr("Только для этого чата на этом устройстве"), style = MaterialTheme.typography.bodyMedium)
    if (themes.isNotEmpty() || walls.isNotEmpty()) {
        Text(tr("Из Telegram"), style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(themes) { theme ->
                val settings = if (dark) theme.darkSettings else theme.lightSettings
                OutlinedButton(enabled = !busy, onClick = { choose(settings.background, settings.accentColor or 0xff000000.toInt()) }) {
                    Text(theme.name)
                }
            }
            items(walls) { wall ->
                OutlinedButton(enabled = !busy, onClick = { choose(wall, config.chatAccent) }) {
                    Text(wall.name.take(24).ifBlank { tr("Обои") })
                }
            }
        }
    }
    if (problem) Text(tr("Обои Telegram сейчас недоступны"), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    TextButton(enabled = config.chosen && !busy, onClick = { store.resetChat() }) { Text(tr("Вернуть общую тему и обои")) }
}
