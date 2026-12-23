package app.yougram.feature.update

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.yougram.BuildConfig
import app.yougram.core.i18n.tr
import app.yougram.core.ui.theme.selectionFill
import app.yougram.core.ui.theme.selectionInk
import app.yougram.ota.PrivateApk
import dev.g000sha256.tdl.TdlClient
import kotlinx.coroutines.*

@Composable
internal fun BetaUpdateCard(client: TdlClient) {
    val feed = remember(client) { BetaFeed(client) }
    val life by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    var tester by remember(client) { mutableStateOf<Tester?>(null) }
    LaunchedEffect(feed, life) {
        if (life == Lifecycle.State.RESUMED) {
            do {
                tester = try { withTimeoutOrNull(8_000) { feed.tester() } }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { null }
                if (tester == null) break
                delay(30_000)
            } while (isActive)
        }
    }
    val owner = tester ?: return
    key(client, owner) {
        val scope = rememberCoroutineScope()
        val context = LocalContext.current
        val installer = remember { PrivateApk(context, yougramOtaConfig()) }
        var open by remember { mutableStateOf(false) }
        var build by remember { mutableStateOf<BetaBuild?>(null) }
        var ready by remember { mutableStateOf(false) }
        var busy by remember { mutableStateOf(false) }
        var note by remember { mutableStateOf("") }
        fun run(action: suspend () -> Unit) {
            if (busy) return
            busy = true
            note = ""
            scope.launch {
                try {
                    if (feed.tester() != owner) { tester = null; return@launch }
                    action()
                } catch (_: TimeoutCancellationException) {
                    note = tr("Telegram не ответил. Попробуйте ещё раз.")
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) {
                    note = tr(if (build == null) "Не удалось проверить бета-версии" else "Ошибка загрузки или проверки APK. Повторите попытку.")
                    ready = false
                } finally { busy = false }
            }
        }
        fun refresh() = run {
            build = null
            ready = false
            build = feed.latest(owner, BuildConfig.VERSION_CODE)
            if (build == null) note = tr("Новых бета-версий нет")
        }
        val colors = MaterialTheme.colorScheme
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = colors.surfaceContainerHigh) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { open = !open; if (open) refresh() }, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.selectionFill, contentColor = colors.selectionInk)) {
                    Icon(Icons.Rounded.Science, null)
                    Text(tr("Бета-тест"), Modifier.padding(start = 10.dp))
                }
                if (open) {
                    val current = build
                    if (current != null) {
                        Text(tr("Сборка №{0} · {1} МБ", current.code, current.size / 1_048_576), style = MaterialTheme.typography.titleMedium)
                    }
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (note.isNotBlank()) Text(note, style = MaterialTheme.typography.bodyMedium)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                        TextButton(enabled = !busy, onClick = ::refresh) { Text(tr("Проверить")) }
                        if (current != null) FilledTonalButton(enabled = !busy, onClick = {
                            run {
                                if (!ready) {
                                    val source = feed.download(owner, current)
                                    installer.stage(owner.id, source, current.code, current.size)
                                    ready = true
                                } else if (!installer.install(owner.id, current.code, current.size) { feed.tester() == owner }) {
                                    note = tr("Разрешите установку и нажмите «Установить» ещё раз")
                                }
                            }
                        }) { Text(tr(if (ready) "Установить" else "Скачать")) }
                    }
                }
            }
        }
    }
}
