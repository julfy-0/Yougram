@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.general

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.ui.component.Button
import app.yougram.core.ui.component.TextButton
import app.yougram.feature.settings.component.ExpressiveConfirmDialog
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
import dev.g000sha256.tdl.dto.Address
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import dev.g000sha256.tdl.dto.Date as TdDate

private enum class Phase { Loading, NoPassword, Locked, Open }

internal sealed interface PassportDialog {
    data object Password : PassportDialog
    data object Personal : PassportDialog
    data object AddressForm : PassportDialog
    data class Identity(val kind: PassportKind) : PassportDialog
    data class Proof(val kind: PassportKind) : PassportDialog
    data object EmailForm : PassportDialog
    data object PhoneForm : PassportDialog
    data class Code(val kind: PassportKind, val value: String) : PassportDialog
    data class Delete(val kind: PassportKind) : PassportDialog
}

private fun kindIcon(kind: PassportKind): ImageVector = when (kind) {
    PassportKind.PersonalDetails -> Icons.Filled.Person
    PassportKind.Passport -> Icons.Filled.Public
    PassportKind.IdentityCard -> Icons.Filled.Badge
    PassportKind.DriverLicense -> Icons.Filled.DirectionsCar
    PassportKind.InternalPassport -> Icons.Filled.Description
    PassportKind.Address -> Icons.Filled.Home
    PassportKind.UtilityBill -> Icons.Filled.Receipt
    PassportKind.BankStatement -> Icons.Filled.AccountBalance
    PassportKind.RentalAgreement -> Icons.Filled.Key
    PassportKind.PassportRegistration, PassportKind.TemporaryRegistration -> Icons.Filled.Description
    PassportKind.Phone -> Icons.Filled.Phone
    PassportKind.Email -> Icons.Filled.Email
}

/** Разбор «ДД.ММ.ГГГГ»; null, если формат неверный. */
private fun parseDate(s: String): TdDate? {
    val p = s.trim().split('.', '/', '-')
    if (p.size != 3) return null
    val d = p[0].toIntOrNull() ?: return null
    val m = p[1].toIntOrNull() ?: return null
    val y = p[2].toIntOrNull() ?: return null
    if (d !in 1..31 || m !in 1..12 || y !in 1900..2200) return null
    return TdDate(day = d, month = m, year = y)
}

private suspend fun copyToCache(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    try {
        val file = File(context.cacheDir, "passport_${System.nanoTime()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } }
            ?: return@withContext null
        file.absolutePath
    } catch (_: Exception) {
        null
    }
}

/**
 * Паспорт Telegram (Настройки → Telegram → «Паспорт»). Порт PassportActivity в режиме управления:
 * личные данные, документы личности, адрес и его подтверждение, телефон и почта. Запросы данных от ботов
 * и сервисов — в PassportRequestDialog.
 */
@Composable
fun PassportScreen(client: TdlClient, contentPadding: PaddingValues) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val api = remember(client) { PassportApi(client) }
    var phase by remember { mutableStateOf(Phase.Loading) }
    var password by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf<Map<PassportKind, PassportEntry>>(emptyMap()) }
    var dialog by remember { mutableStateOf<PassportDialog?>(null) }
    var busy by remember { mutableStateOf(false) }
    var pickCallback by remember { mutableStateOf<((String?) -> Unit)?>(null) }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    fun fail(e: Throwable) {
        val m = e.message.orEmpty()
        toast(
            when {
                m.contains("PASSWORD_HASH_INVALID") -> tr("Неверный пароль")
                m.isNotEmpty() -> m
                else -> tr("Ошибка")
            },
        )
    }

    /** Выполнить запрос, затем перечитать данные. */
    fun op(refresh: Boolean = true, block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                block()
                if (refresh) entries = api.load(password)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e)
            }
            busy = false
        }
    }

    LaunchedEffect(Unit) {
        try {
            val (has, _) = api.state()
            phase = if (has) Phase.Locked else Phase.NoPassword
            if (has) dialog = PassportDialog.Password
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            fail(e)
            phase = Phase.Locked
        }
    }

    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SettingsPageColumn(contentPadding) {
            when (phase) {
                Phase.Loading -> ExpressiveLoadingBox()
                Phase.NoPassword -> ExpressiveEmptyState(
                    polygon = MaterialShapes.Cookie6Sided,
                    icon = Icons.Filled.Lock,
                    title = "Нужен облачный пароль",
                    text = "Паспорт защищён облачным паролем. Включите двухэтапную аутентификацию в разделе «Безопасность» и вернитесь сюда.",
                )
                Phase.Locked -> {
                    HubSummaryCard(
                        title = "Паспорт Telegram",
                        subtitle = "Личные данные и документы, зашифрованные вашим облачным паролем",
                        icon = Icons.Filled.VerifiedUser,
                        polygon = MaterialShapes.Cookie9Sided,
                        chips = listOf(tr("Защищено паролем") to true),
                    )
                    SettingGroup {
                        item { SettingRow("Ввести облачный пароль", icon = Icons.Filled.Lock, onClick = { dialog = PassportDialog.Password }) }
                    }
                }
                Phase.Open -> {
                    HubSummaryCard(
                        title = "Паспорт Telegram",
                        subtitle = "Данные хранятся зашифрованными и передаются только по вашему согласию",
                        icon = Icons.Filled.VerifiedUser,
                        polygon = MaterialShapes.Cookie9Sided,
                        chips = listOf(tr("Заполнено: ${entries.size}") to entries.isNotEmpty()),
                    )
                    kindSection("Личные данные", listOf(PassportKind.PersonalDetails), entries, busy,
                        onOpen = { dialog = PassportDialog.Personal }, onDelete = { dialog = PassportDialog.Delete(it) })
                    kindSection("Документы личности",
                        listOf(PassportKind.Passport, PassportKind.IdentityCard, PassportKind.DriverLicense, PassportKind.InternalPassport),
                        entries, busy,
                        onOpen = { dialog = PassportDialog.Identity(it) }, onDelete = { dialog = PassportDialog.Delete(it) })
                    kindSection("Адрес", listOf(PassportKind.Address), entries, busy,
                        onOpen = { dialog = PassportDialog.AddressForm }, onDelete = { dialog = PassportDialog.Delete(it) })
                    kindSection("Подтверждение адреса",
                        listOf(PassportKind.UtilityBill, PassportKind.BankStatement, PassportKind.RentalAgreement,
                            PassportKind.PassportRegistration, PassportKind.TemporaryRegistration),
                        entries, busy,
                        onOpen = { dialog = PassportDialog.Proof(it) }, onDelete = { dialog = PassportDialog.Delete(it) })
                    kindSection("Контакты", listOf(PassportKind.Phone, PassportKind.Email), entries, busy,
                        onOpen = { dialog = if (it == PassportKind.Phone) PassportDialog.PhoneForm else PassportDialog.EmailForm },
                        onDelete = { dialog = PassportDialog.Delete(it) })
                }
            }
        }

        when (val d = dialog) {
            null -> Unit
            PassportDialog.Password -> ExpressiveEditDialog(
                icon = Icons.Filled.Lock,
                title = "Облачный пароль",
                labels = listOf("Пароль"),
                initial = listOf(""),
                secretIndices = setOf(0),
                description = "Пароль нужен, чтобы открыть и изменить данные Паспорта.",
                confirmLabel = "Открыть",
                onDismiss = { dialog = null },
                onConfirm = { v ->
                    dialog = null
                    val pw = v[0]
                    if (pw.isNotEmpty()) op(refresh = false) {
                        entries = api.load(pw)
                        password = pw
                        phase = Phase.Open
                    }
                },
            )
            is PassportDialog.Delete -> ExpressiveConfirmDialog(
                icon = Icons.Filled.Delete,
                title = "Удалить данные?",
                text = tr(d.kind.title) + " — " + tr("данные будут удалены из Паспорта."),
                confirmLabel = "Удалить",
                onDismiss = { dialog = null },
                onConfirm = {
                    dialog = null
                    op { api.delete(d.kind) }
                },
            )
            else -> PassportEditorHost(
                dialog = d, onDialog = { dialog = it }, api = api, password = password, entries = entries,
                onOp = { refresh, block -> op(refresh, block) }, toast = ::toast,
            )
        }
    }
}

/** Секция списка: строки видов данных с пометкой «заполнено» и кнопкой удаления. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.kindSection(
    title: String,
    kinds: List<PassportKind>,
    entries: Map<PassportKind, PassportEntry>,
    busy: Boolean,
    onOpen: (PassportKind) -> Unit,
    onDelete: (PassportKind) -> Unit,
) {
    ExpressiveSectionHeader(title)
    SettingGroup {
        kinds.forEach { kind ->
            item {
                val e = entries[kind]
                SettingRow(
                    title = kind.title,
                    subtitle = e?.summary?.takeIf { it.isNotBlank() } ?: "Не добавлено",
                    icon = kindIcon(kind),
                    onClick = { if (!busy) onOpen(kind) },
                    trailing = if (e != null) {
                        {
                            IconButton(onClick = { if (!busy) onDelete(kind) }) {
                                Icon(Icons.Filled.Delete, contentDescription = tr("Удалить"))
                            }
                        }
                    } else null,
                )
            }
        }
    }
}

/**
 * Окно документа. Для документов личности: номер, срок действия, фото лицевой (и обратной) стороны.
 * Для подтверждения адреса: одно или несколько фото. Файлы копируются в кэш приложения.
 */
@Composable
private fun DocumentDialog(
    kind: PassportKind,
    initialNumber: String,
    initialExpiry: String,
    onPick: ((String?) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onError: (String) -> Unit,
    onConfirm: (number: String, expiry: TdDate?, front: String?, back: String?, files: List<String>, selfie: String?, translations: List<String>) -> Unit,
) {
    var number by remember { mutableStateOf(initialNumber) }
    var expiry by remember { mutableStateOf(initialExpiry) }
    var front by remember { mutableStateOf<String?>(null) }
    var back by remember { mutableStateOf<String?>(null) }
    var selfie by remember { mutableStateOf<String?>(null) }
    val translations = remember { mutableStateListOf<String>() }
    val files = remember { mutableStateListOf<String>() }
    val identity = kind.isIdentity

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        title = { Text(kind.title) },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (identity) {
                    OutlinedTextField(
                        value = number, onValueChange = { number = it }, singleLine = true,
                        label = { Text("Номер документа") }, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                    )
                    OutlinedTextField(
                        value = expiry, onValueChange = { expiry = it }, singleLine = true,
                        label = { Text("Срок действия (ДД.ММ.ГГГГ, можно пусто)") }, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                    )
                    TextButton(onClick = { onPick { front = it ?: front } }) {
                        Icon(if (front != null) Icons.Filled.Check else Icons.Filled.AddAPhoto, null)
                        Text(if (front != null) "Лицевая сторона выбрана" else "Фото лицевой стороны")
                    }
                    if (kind.hasReverse) {
                        TextButton(onClick = { onPick { back = it ?: back } }) {
                            Icon(if (back != null) Icons.Filled.Check else Icons.Filled.AddAPhoto, null)
                            Text(if (back != null) "Обратная сторона выбрана" else "Фото обратной стороны")
                        }
                    }
                } else {
                    TextButton(onClick = { onPick { p -> if (p != null && files.size < 20) files.add(p) } }) {
                        Icon(Icons.Filled.AddAPhoto, null)
                        Text(if (files.isEmpty()) "Добавить фото" else tr("Фото: ${files.size} — добавить ещё"))
                    }
                }
                if (identity) {
                    TextButton(onClick = { onPick { selfie = it ?: selfie } }) {
                        Icon(if (selfie != null) Icons.Filled.Check else Icons.Filled.AddAPhoto, null)
                        Text(if (selfie != null) "Селфи с документом выбрано" else "Селфи с документом (необязательно)")
                    }
                }
                TextButton(onClick = { onPick { p -> if (p != null && translations.size < 20) translations.add(p) } }) {
                    Icon(if (translations.isNotEmpty()) Icons.Filled.Check else Icons.Filled.AddAPhoto, null)
                    Text(if (translations.isEmpty()) "Перевод документа (необязательно)" else tr("Переводов: ${translations.size} — добавить ещё"))
                }
                Text(
                    "Старые фото не показываются, поэтому при изменении выберите их заново.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                if (identity) {
                    val exp = if (expiry.isBlank()) null else parseDate(expiry)
                    when {
                        number.isBlank() -> onError(tr("Введите номер документа"))
                        expiry.isNotBlank() && exp == null -> onError(tr("Дата в формате ДД.ММ.ГГГГ"))
                        front == null -> onError(tr("Добавьте фото лицевой стороны"))
                        kind.hasReverse && back == null -> onError(tr("Добавьте фото обратной стороны"))
                        else -> onConfirm(number.trim(), exp, front, back, emptyList(), selfie, translations.toList())
                    }
                } else if (files.isEmpty()) {
                    onError(tr("Добавьте хотя бы одно фото"))
                } else {
                    onConfirm("", null, null, null, files.toList(), null, translations.toList())
                }
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

/** Диалоги редактирования Паспорта (личные данные, адрес, документы, контакты). Общие для страницы настроек и окна запроса. */
@Composable
internal fun PassportEditorHost(
    dialog: PassportDialog?,
    onDialog: (PassportDialog?) -> Unit,
    api: PassportApi,
    password: String,
    entries: Map<PassportKind, PassportEntry>,
    onOp: (Boolean, suspend () -> Unit) -> Unit,
    toast: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pickCallback by remember { mutableStateOf<((String?) -> Unit)?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val cb = pickCallback
        pickCallback = null
        if (uri != null && cb != null) scope.launch { cb(copyToCache(context, uri)) }
    }
    fun pick(cb: (String?) -> Unit) {
        pickCallback = cb
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val runOp = onOp
    fun op(refresh: Boolean = true, block: suspend () -> Unit) = runOp(refresh, block)
    when (val d = dialog) {
        null -> Unit
            PassportDialog.Personal -> {
                val p = entries[PassportKind.PersonalDetails]?.personal
                ExpressiveEditDialog(
                    icon = Icons.Filled.Person,
                    title = "Личные данные",
                    labels = listOf("Имя", "Отчество", "Фамилия", "Дата рождения (ДД.ММ.ГГГГ)", "Пол (м/ж)", "Гражданство (код, напр. UA)", "Страна проживания (код)"),
                    initial = listOf(
                        p?.firstName.orEmpty(), p?.middleName.orEmpty(), p?.lastName.orEmpty(),
                        p?.birthdate?.format().orEmpty(),
                        when (p?.gender) { "male" -> "м"; "female" -> "ж"; else -> "" },
                        p?.countryCode.orEmpty(), p?.residenceCountryCode.orEmpty(),
                    ),
                    onDismiss = { onDialog(null) },
                    onConfirm = { v ->
                        val birth = parseDate(v[3])
                        val gender = when (v[4].trim().lowercase().firstOrNull()) { 'м', 'm' -> "male"; 'ж', 'f' -> "female"; else -> "" }
                        if (v[0].isBlank() || v[2].isBlank() || birth == null || gender.isEmpty() || v[5].length != 2 || v[6].length != 2) {
                            toast(tr("Заполните имя, фамилию, дату рождения, пол и двухбуквенные коды стран"))
                        } else {
                            onDialog(null)
                            op {
                                api.savePersonal(
                                    password,
                                    PersonalForm(v[0].trim(), v[1].trim(), v[2].trim(), birth, gender, v[5].trim().uppercase(), v[6].trim().uppercase()),
                                )
                            }
                        }
                    },
                )
            }
            PassportDialog.AddressForm -> {
                val a = entries[PassportKind.Address]?.address
                ExpressiveEditDialog(
                    icon = Icons.Filled.Home,
                    title = "Адрес",
                    labels = listOf("Улица, дом", "Квартира, офис", "Город", "Область", "Индекс", "Страна (код, напр. UA)"),
                    initial = listOf(
                        a?.streetLine1.orEmpty(), a?.streetLine2.orEmpty(), a?.city.orEmpty(),
                        a?.state.orEmpty(), a?.postalCode.orEmpty(), a?.countryCode.orEmpty(),
                    ),
                    onDismiss = { onDialog(null) },
                    onConfirm = { v ->
                        if (v[0].isBlank() || v[2].isBlank() || v[4].isBlank() || v[5].length != 2) {
                            toast(tr("Заполните улицу, город, индекс и двухбуквенный код страны"))
                        } else {
                            onDialog(null)
                            op {
                                api.saveAddress(
                                    password,
                                    Address(
                                        countryCode = v[5].trim().uppercase(), state = v[3].trim(), city = v[2].trim(),
                                        streetLine1 = v[0].trim(), streetLine2 = v[1].trim(), postalCode = v[4].trim(),
                                    ),
                                )
                            }
                        }
                    },
                )
            }
            is PassportDialog.Identity -> {
                val e = entries[d.kind]
                DocumentDialog(
                    kind = d.kind,
                    initialNumber = e?.number.orEmpty(),
                    initialExpiry = e?.expiry.orEmpty(),
                    onPick = ::pick,
                    onDismiss = { onDialog(null) },
                    onError = toast,
                    onConfirm = { number, expiry, front, back, _, selfie, translations ->
                        onDialog(null)
                        op { api.saveIdentity(d.kind, password, number, expiry, front!!, back, selfie, translations) }
                    },
                )
            }
            is PassportDialog.Proof -> DocumentDialog(
                kind = d.kind,
                initialNumber = "",
                initialExpiry = "",
                onPick = ::pick,
                onDismiss = { onDialog(null) },
                onError = toast,
                onConfirm = { _, _, _, _, files, _, translations ->
                    onDialog(null)
                    op { api.saveProof(d.kind, password, files, translations) }
                },
            )
            PassportDialog.EmailForm -> ExpressiveEditDialog(
                icon = Icons.Filled.Email,
                title = "Электронная почта",
                labels = listOf("Адрес почты"),
                initial = listOf(entries[PassportKind.Email]?.summary.orEmpty()),
                description = "Мы отправим код подтверждения на этот адрес.",
                confirmLabel = "Отправить код",
                keyboardType = KeyboardType.Email,
                onDismiss = { onDialog(null) },
                onConfirm = { v ->
                    val mail = v[0].trim()
                    if (!mail.contains('@')) toast(tr("Введите адрес почты")) else {
                        onDialog(null)
                        op(refresh = false) {
                            api.sendEmailCode(mail)
                            onDialog(PassportDialog.Code(PassportKind.Email, mail))
                        }
                    }
                },
            )
            PassportDialog.PhoneForm -> ExpressiveEditDialog(
                icon = Icons.Filled.Phone,
                title = "Номер телефона",
                labels = listOf("Номер (с кодом страны)"),
                initial = listOf(entries[PassportKind.Phone]?.summary.orEmpty()),
                description = "Мы отправим код подтверждения на этот номер.",
                confirmLabel = "Отправить код",
                keyboardType = KeyboardType.Phone,
                onDismiss = { onDialog(null) },
                onConfirm = { v ->
                    val phone = v[0].filter { it.isDigit() }
                    if (phone.length < 7) toast(tr("Введите номер телефона")) else {
                        onDialog(null)
                        op(refresh = false) {
                            api.sendPhoneCode(phone)
                            onDialog(PassportDialog.Code(PassportKind.Phone, phone))
                        }
                    }
                },
            )
            is PassportDialog.Code -> ExpressiveEditDialog(
                icon = kindIcon(d.kind),
                title = "Код подтверждения",
                labels = listOf("Код"),
                initial = listOf(""),
                description = d.value,
                confirmLabel = "Подтвердить",
                keyboardType = KeyboardType.Number,
                onDismiss = { onDialog(null) },
                onConfirm = { v ->
                    val code = v[0].trim()
                    if (code.isNotEmpty()) {
                        onDialog(null)
                        op {
                            if (d.kind == PassportKind.Email) api.saveEmail(password, d.value, code)
                            else api.savePhone(password, d.value, code)
                        }
                    }
                },
            )
        else -> Unit
    }
}

/** Какой диалог открыть для вида данных. */
internal fun passportDialogFor(kind: PassportKind): PassportDialog = when (kind) {
    PassportKind.PersonalDetails -> PassportDialog.Personal
    PassportKind.Address -> PassportDialog.AddressForm
    PassportKind.Phone -> PassportDialog.PhoneForm
    PassportKind.Email -> PassportDialog.EmailForm
    PassportKind.Passport, PassportKind.IdentityCard, PassportKind.DriverLicense, PassportKind.InternalPassport -> PassportDialog.Identity(kind)
    else -> PassportDialog.Proof(kind)
}
