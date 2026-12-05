@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.general

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.ui.component.Button
import app.yougram.core.ui.component.openExternally
import app.yougram.feature.settings.component.ExpressiveEditDialog
import app.yougram.feature.settings.component.ExpressiveEmptyState
import app.yougram.feature.settings.component.ExpressiveLoadingBox
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.HubSummaryCard
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsPageColumn
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.dto.PassportAuthorizationForm
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Параметры запроса из ссылки tg://passport?bot_id=…&scope=…&public_key=…&nonce=…&callback_url=… */
data class PassportRequestParams(
    val botUserId: Long,
    val scope: String,
    val publicKey: String,
    val nonce: String,
    val callbackUrl: String,
)

private enum class ReqPhase { Loading, NoPassword, Locked, Review }

/**
 * Запрос данных Паспорта от бота или сервиса (порт PassportActivity в режиме TYPE_REQUEST).
 * Показывает, кто и что просит, просит облачный пароль, подбирает сохранённые данные под каждое
 * требование и отправляет выбранное через sendPassportAuthorizationForm. Недостающее можно заполнить прямо здесь
 * (те же диалоги, что в «Настройки → Telegram → Паспорт»), после чего требования пересопоставляются. После отправки или отмены открывается callback_url
 * с tg_passport=success / cancel, если он был в ссылке.
 */
@Composable
fun PassportRequestDialog(client: TdlClient, request: PassportRequestParams, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val api = remember(client) { PassportApi(client) }
    var phase by remember { mutableStateOf(ReqPhase.Loading) }
    var form by remember { mutableStateOf<PassportAuthorizationForm?>(null) }
    var botName by remember { mutableStateOf("") }
    var matched by remember { mutableStateOf<PassportRequestForm?>(null) }
    var askPassword by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val chosen = remember { mutableStateMapOf<Int, PassportKind>() }
    var password by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf<Map<PassportKind, PassportEntry>>(emptyMap()) }
    var editor by remember { mutableStateOf<PassportDialog?>(null) }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    /** Применить результат сопоставления: недавно ставшие готовыми варианты выбираются сами, уже выбранные остаются. */
    fun applyMatch(result: PassportRequestForm) {
        result.required.forEachIndexed { i, item ->
            val current = chosen[i]
            if (current == null || item.options.none { it.kind == current && it.ready }) {
                chosen.remove(i)
                item.options.firstOrNull { it.ready }?.let { chosen[i] = it.kind }
            }
        }
        matched = result
    }

    /** Выполнить изменение Паспорта, затем перечитать данные и пересопоставить с требованиями запроса. */
    fun edit(refresh: Boolean, block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                block()
                if (refresh) {
                    val f = form
                    entries = api.load(password)
                    if (f != null) applyMatch(api.matchForm(f, botName, password))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(e.message?.takeIf { it.isNotEmpty() } ?: tr("Ошибка"))
            }
            busy = false
        }
    }

    fun finish(success: Boolean?) {
        // success == null — закрыли из-за ошибки загрузки: сервису ничего не сообщаем.
        if (success != null && request.callbackUrl.isNotBlank()) {
            val sep = if (request.callbackUrl.contains('?')) "&" else "?"
            openExternally(context, request.callbackUrl + sep + "tg_passport=" + if (success) "success" else "cancel")
        }
        onClose()
    }

    LaunchedEffect(request) {
        try {
            val (has, _) = api.state()
            if (!has) {
                phase = ReqPhase.NoPassword
                return@LaunchedEffect
            }
            botName = api.botName(request.botUserId)
            form = api.loadForm(request.botUserId, request.scope, request.publicKey, request.nonce)
            phase = ReqPhase.Locked
            askPassword = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            toast(e.message?.takeIf { it.isNotEmpty() } ?: tr("Не удалось открыть запрос"))
            finish(null)
        }
    }

    Dialog(
        onDismissRequest = { finish(false) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            CompositionLocalProvider(LocalExpressiveSettings provides true) {
                Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        IconButton(onClick = { finish(false) }) { Icon(Icons.Filled.Close, contentDescription = tr("Закрыть")) }
                        Text("Запрос данных Паспорта", style = MaterialTheme.typography.titleLarge)
                    }
                    Column(Modifier.weight(1f)) {
                        SettingsPageColumn(PaddingValues(bottom = 12.dp)) {
                            when (phase) {
                                ReqPhase.Loading -> ExpressiveLoadingBox()
                                ReqPhase.NoPassword -> ExpressiveEmptyState(
                                    polygon = MaterialShapes.Cookie6Sided,
                                    icon = Icons.Filled.Lock,
                                    title = "Нужен облачный пароль",
                                    text = "Данные Паспорта защищены облачным паролем. Включите двухэтапную аутентификацию в разделе «Безопасность», заполните Паспорт и откройте запрос снова.",
                                )
                                ReqPhase.Locked -> {
                                    HubSummaryCard(
                                        title = botName.ifBlank { "Сервис" },
                                        subtitle = "Просит доступ к данным вашего Паспорта",
                                        icon = Icons.Filled.VerifiedUser,
                                        polygon = MaterialShapes.Cookie9Sided,
                                        chips = listOf(tr("Нужен облачный пароль") to true),
                                    )
                                    SettingGroup {
                                        item { SettingRow("Ввести облачный пароль", icon = Icons.Filled.Lock, onClick = { askPassword = true }) }
                                    }
                                }
                                ReqPhase.Review -> {
                                    val m = matched
                                    if (m != null) {
                                        HubSummaryCard(
                                            title = m.botName.ifBlank { "Сервис" },
                                            subtitle = "Просит передать эти данные. Они уйдут зашифрованными, только если вы подтвердите.",
                                            icon = Icons.Filled.VerifiedUser,
                                            polygon = MaterialShapes.Cookie9Sided,
                                            chips = listOf(tr("Требований: ${m.required.size}") to true),
                                        )
                                        m.required.forEachIndexed { index, req ->
                                            ExpressiveSectionHeader(
                                                if (req.options.size > 1) "Что-то одно из списка" else "Требуется",
                                            )
                                            SettingGroup {
                                                req.options.forEach { opt ->
                                                    item {
                                                        val selected = chosen[index] == opt.kind
                                                        SettingRow(
                                                            title = opt.kind.title,
                                                            subtitle = optionSubtitle(opt),
                                                            icon = if (opt.ready) Icons.Filled.Check else null,
                                                            onClick = if (opt.ready) ({ chosen[index] = opt.kind }) else ({ editor = passportDialogFor(opt.kind) }),
                                                            trailing = if (opt.ready && req.options.size > 1) {
                                                                { RadioButton(selected = selected, onClick = { chosen[index] = opt.kind }) }
                                                            } else null,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (m.privacyPolicyUrl.isNotBlank()) {
                                            SettingGroup {
                                                item {
                                                    SettingRow(
                                                        "Политика конфиденциальности сервиса",
                                                        icon = Icons.Filled.Shield,
                                                        onClick = { openExternally(context, m.privacyPolicyUrl) },
                                                    )
                                                }
                                            }
                                        }
                                        val complete = m.required.indices.all { chosen[it] != null }
                                        if (!complete) {
                                            Text(
                                                "Не всё заполнено. Нажмите на пункт без галочки, заполните данные — они сохранятся в Паспорте.",
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.error,
                                                textAlign = TextAlign.Start,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    val m = matched
                    if (phase == ReqPhase.Review && m != null) {
                        val complete = m.required.indices.all { chosen[it] != null }
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (busy) return@Button
                                    busy = true
                                    scope.launch {
                                        try {
                                            val kinds = m.required.indices.mapNotNull { chosen[it] }.distinct()
                                            api.sendForm(m.id, kinds)
                                            finish(true)
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            toast(e.message?.takeIf { it.isNotEmpty() } ?: tr("Ошибка"))
                                            busy = false
                                        }
                                    }
                                },
                                enabled = complete && !busy,
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("Отправить данные") }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }

    if (phase == ReqPhase.Review) {
        PassportEditorHost(
            dialog = editor, onDialog = { editor = it }, api = api, password = password, entries = entries,
            onOp = { refresh, block -> edit(refresh, block) }, toast = ::toast,
        )
    }

    if (askPassword) {
        ExpressiveEditDialog(
            icon = Icons.Filled.Lock,
            title = "Облачный пароль",
            labels = listOf("Пароль"),
            initial = listOf(""),
            secretIndices = setOf(0),
            description = "Пароль нужен, чтобы расшифровать данные Паспорта и передать их сервису.",
            confirmLabel = "Открыть",
            onDismiss = { askPassword = false },
            onConfirm = { v ->
                askPassword = false
                val f = form ?: return@ExpressiveEditDialog
                scope.launch {
                    try {
                        val result = api.matchForm(f, botName, v[0])
                        password = v[0]
                        entries = runCatching { api.load(v[0]) }.getOrDefault(emptyMap())
                        chosen.clear()
                        applyMatch(result)
                        phase = ReqPhase.Review
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        val msg = e.message.orEmpty()
                        toast(if (msg.contains("PASSWORD_HASH_INVALID")) tr("Неверный пароль") else msg.ifEmpty { tr("Ошибка") })
                    }
                }
            },
        )
    }
}

private fun optionSubtitle(o: RequestOption): String {
    val parts = ArrayList<String>()
    if (o.entry == null) parts += "Не заполнено" else if (o.entry.summary.isNotBlank()) parts += o.entry.summary
    if (o.entry != null && o.selfieRequired && !o.ready && o.errors.isEmpty()) parts += "нужно селфи с документом и/или перевод"
    parts += o.errors
    return parts.joinToString(" · ")
}
