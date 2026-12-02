@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.general

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.ui.OWN_PHONE_MASK
import app.yougram.core.ui.OWN_USERNAME_MASK
import app.yougram.core.ui.component.Button
import app.yougram.core.ui.component.TextButton
import app.yougram.core.ui.rememberOwnContactsHidden
import app.yougram.feature.account.data.AccountManager
import app.yougram.feature.account.data.BIO_MAX_LENGTH
import app.yougram.feature.account.data.BirthdateInfo
import app.yougram.feature.account.data.PersonalChatOption
import app.yougram.feature.account.data.PrivacyKey
import app.yougram.feature.account.data.PrivacyLevel
import app.yougram.feature.badge.data.YougramBadge
import app.yougram.feature.settings.SettingsDetailsViewModel
import app.yougram.feature.settings.component.DangerButton
import app.yougram.feature.settings.component.ExpressiveChoiceSheet
import app.yougram.feature.settings.component.ExpressiveConfirmDialog
import app.yougram.feature.settings.component.ExpressiveEditDialog
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.ExpressiveStatusCard
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.LocalSegmentSource
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn
import app.yougram.feature.settings.component.StatusChip
import app.yougram.feature.settings.component.ToneBadge
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class AccountDialog { Username, Phone, Birthdate, Channels, AddAccount, Logout, DeleteAvatar }

/**
 * Экран «Аккаунт» в стиле Material 3 Expressive: сводка профиля вверху, данные аккаунта, имя и «О себе»
 * с явной кнопкой сохранения, личный канал, учётные записи. Все диалоги и выбор — Expressive
 * (фигурные значки, крупные скругления, нижние шторки).
 */
@Composable
fun AccountScreen(viewModel: SettingsDetailsViewModel, accountManager: AccountManager, contentPadding: PaddingValues) {
    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        AccountContent(viewModel, accountManager, contentPadding)
    }
}

@Composable
private fun AccountContent(viewModel: SettingsDetailsViewModel, accountManager: AccountManager, contentPadding: PaddingValues) {
    val state by viewModel.state.collectAsState()
    val focus = LocalFocusManager.current
    LaunchedEffect(Unit) {
        viewModel.loadAccount()
        viewModel.loadAvatarState()
        viewModel.loadPrivacy(listOf(PrivacyKey.Birthdate, PrivacyKey.Bio))
    }
    var dialog by remember { mutableStateOf<AccountDialog?>(null) }
    var privacyEdit by remember { mutableStateOf<PrivacyKey?>(null) }
    val account = state.account

    // Локальные копии полей: правятся прямо в карточках, сохраняются при уходе из поля, по кнопке и с экрана.
    var first by remember(account?.firstName) { mutableStateOf(account?.firstName.orEmpty()) }
    var last by remember(account?.lastName) { mutableStateOf(account?.lastName.orEmpty()) }
    // Метка и баннер Yougram лежат в конце bio невидимыми символами: в поле их не показываем и при сохранении возвращаем.
    val bioTail = YougramBadge.tail(account?.bio.orEmpty())
    var bio by remember(account?.bio) { mutableStateOf(YougramBadge.strip(account?.bio.orEmpty())) }

    // Что уже отправлено на сохранение: уход фокуса и кнопка не должны сохранять одно и то же дважды.
    val sent = remember(account) { SentValues() }

    val flush by rememberUpdatedState {
        val a = account
        if (a != null) {
            val f = first.trim()
            val l = last.trim()
            if (f.isNotEmpty() && (f != a.firstName || l != a.lastName) && sent.name != f to l) {
                sent.name = f to l
                viewModel.saveName(first, last)
            }
            val b = bio.trim()
            if (b != YougramBadge.strip(a.bio) && sent.bio != b) {
                sent.bio = b
                viewModel.saveBio(bio)
            }
        }
    }
    DisposableEffect(Unit) { onDispose { flush() } }

    val dirty = account != null && (
        (first.isNotBlank() && (first.trim() != account.firstName || last.trim() != account.lastName)) ||
            bio.trim() != YougramBadge.strip(account.bio)
        )

    val hideOwn = rememberOwnContactsHidden()
    val fullName = "$first $last".trim()
    val chips = listOf(
        StatusChip("Имя пользователя", account?.username != null),
        StatusChip("День рождения", account?.birthdate != null),
        StatusChip("О себе", bio.isNotBlank()),
        StatusChip("Личный канал", account?.personalChatTitle != null),
    )

    SettingsPageColumn(contentPadding) {
        ExpressiveStatusCard(
            title = fullName.ifEmpty { "Ваш профиль" },
            subtitle = "Заполнено ${chips.count { it.on }} из ${chips.size}",
            icon = Icons.Filled.Person,
            polygon = MaterialShapes.Cookie9Sided,
            chips = chips,
        )

        // ── Данные аккаунта ──────────────────────────────────────────────
        ExpressiveSectionHeader("Данные аккаунта")
        SettingGroup {
            item {
                SettingRow(
                    if (hideOwn) OWN_PHONE_MASK else account?.phone?.ifEmpty { "—" } ?: "…",
                    subtitle = if (hideOwn) "Номер скрыт" else "Номер телефона",
                    icon = Icons.Filled.Phone,
                    onClick = if (hideOwn) null else ({ if (account != null) dialog = AccountDialog.Phone }),
                    trailing = if (hideOwn) null else ({ Chevron() }),
                )
            }
            item {
                SettingRow(
                    if (hideOwn) OWN_USERNAME_MASK else account?.username?.let { "@$it" } ?: "Не задано",
                    subtitle = "Имя пользователя",
                    icon = Icons.Filled.AlternateEmail,
                    onClick = if (hideOwn) null else ({ if (account != null) dialog = AccountDialog.Username }),
                    trailing = if (hideOwn) null else ({ Chevron() }),
                )
            }
            item {
                SettingRow(
                    account?.birthdate?.format() ?: "Не указан",
                    subtitle = "День рождения",
                    icon = Icons.Filled.Cake,
                    onClick = { if (account != null) dialog = AccountDialog.Birthdate },
                    trailing = { Chevron() },
                )
            }
            item {
                SettingRow(
                    "Кто видит день рождения",
                    icon = Icons.Filled.Visibility,
                    value = state.privacy[PrivacyKey.Birthdate]?.label ?: "…",
                    onClick = { privacyEdit = PrivacyKey.Birthdate },
                )
            }
        }

        // ── Имя ──────────────────────────────────────────────────────────
        ExpressiveSectionHeader("Ваше имя")
        SettingGroup {
            item {
                AccountField(
                    value = first,
                    onValueChange = { first = it },
                    label = "Имя",
                    onFocusLost = { flush() },
                    isError = account != null && first.isBlank(),
                    supporting = if (account != null && first.isBlank()) "Имя не может быть пустым" else null,
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    imeAction = ImeAction.Next,
                )
            }
            item {
                AccountField(
                    value = last,
                    onValueChange = { last = it },
                    label = "Фамилия (необязательно)",
                    onFocusLost = { flush() },
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                )
            }
        }

        // ── О себе ───────────────────────────────────────────────────────
        ExpressiveSectionHeader("О себе")
        SettingGroup {
            item {
                val left = BIO_MAX_LENGTH - bioTail.length - bio.length
                AccountField(
                    value = bio,
                    onValueChange = { if (it.length <= BIO_MAX_LENGTH - bioTail.length) bio = it },
                    label = "Расскажите о себе",
                    onFocusLost = { flush() },
                    singleLine = false,
                    counter = left,
                    imeAction = ImeAction.Default,
                )
            }
            item {
                SettingRow(
                    "Кто видит «О себе»",
                    icon = Icons.Filled.Visibility,
                    value = state.privacy[PrivacyKey.Bio]?.label ?: "…",
                    onClick = { privacyEdit = PrivacyKey.Bio },
                )
            }
        }

        // Явная кнопка сохранения появляется, пока есть несохранённые правки.
        AnimatedVisibility(
            visible = dirty,
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), initialScale = 0.92f),
            exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                scaleOut(MaterialTheme.motionScheme.defaultSpatialSpec(), targetScale = 0.92f),
        ) {
            Button(
                onClick = {
                    // Кнопка сохраняет всегда (в том числе повторно после ошибки), уход фокуса ничего не продублирует.
                    sent.name = null
                    sent.bio = null
                    flush()
                    focus.clearFocus()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Text("Сохранить изменения", style = MaterialTheme.typography.titleMedium)
            }
        }
        SettingsFootnote("Изменения также сохраняются сами, когда вы выходите из поля или закрываете экран.")

        // ── Личный канал ─────────────────────────────────────────────────
        ExpressiveSectionHeader("Личный канал")
        SettingGroup {
            item {
                if (account?.personalChatTitle != null) {
                    SettingRow(
                        "Личный канал",
                        subtitle = account.personalChatTitle,
                        icon = Icons.Filled.Campaign,
                        onClick = { openChannels(viewModel) { dialog = AccountDialog.Channels } },
                        trailing = { Chevron() },
                    )
                } else {
                    SettingRow(
                        "Добавить личный канал",
                        subtitle = "Покажите свой канал в профиле",
                        icon = Icons.Filled.Campaign,
                        onClick = { if (account != null) openChannels(viewModel) { dialog = AccountDialog.Channels } },
                        trailing = { Chevron() },
                    )
                }
            }
        }

        // ── Фото профиля ─────────────────────────────────────────────────
        if (state.hasAvatar) {
            ExpressiveSectionHeader("Фото профиля")
            SettingGroup {
                item {
                    DangerRow(
                        title = "Удалить фото профиля",
                        subtitle = "Предыдущее фото станет текущим",
                        icon = Icons.Filled.Delete,
                        onClick = { dialog = AccountDialog.DeleteAvatar },
                    )
                }
            }
        }

        // ── Учётные записи ───────────────────────────────────────────────
        ExpressiveSectionHeader("Учётные записи")
        SettingGroup {
            item {
                SettingRow(
                    "Добавить аккаунт",
                    subtitle = "Войти с другим номером телефона",
                    icon = Icons.Filled.PersonAdd,
                    onClick = { dialog = AccountDialog.AddAccount },
                    trailing = { Chevron() },
                )
            }
        }
        DangerButton(
            text = "Выйти из аккаунта",
            icon = Icons.AutoMirrored.Filled.Logout,
            onClick = { dialog = AccountDialog.Logout },
        )
        SettingsFootnote("При выходе локальные данные на этом устройстве будут удалены. Войти снова можно по номеру телефона или QR-коду.")
    }

    // ── Диалоги и шторки ─────────────────────────────────────────────────
    when (dialog) {
        AccountDialog.Username -> ExpressiveEditDialog(
            icon = Icons.Filled.AlternateEmail,
            title = "Имя пользователя",
            labels = listOf("Имя пользователя"),
            initial = listOf(account?.username.orEmpty()),
            description = "Можно использовать a–z, 0–9 и подчёркивание, не меньше 5 символов. По нему вас смогут найти без номера телефона.",
            onConfirm = { values ->
                viewModel.saveUsername(values[0].trim().removePrefix("@"))
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        AccountDialog.Phone -> ExpressiveEditDialog(
            icon = Icons.Filled.Phone,
            title = "Новый номер телефона",
            labels = listOf("Номер телефона"),
            initial = listOf("+"),
            description = "На новый номер придёт код подтверждения.",
            confirmLabel = "Продолжить",
            keyboardType = KeyboardType.Phone,
            onConfirm = { values ->
                viewModel.requestPhoneChange(values[0])
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        AccountDialog.Birthdate -> BirthdateDialog(
            initial = account?.birthdate,
            onSave = { value ->
                viewModel.saveBirthdate(value)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        AccountDialog.Channels -> {
            val chats = state.personalChats
            if (chats != null) {
                if (chats.isEmpty()) {
                    InfoDialog(
                        icon = Icons.Filled.Campaign,
                        title = "Личный канал",
                        text = "Нет каналов, которые можно выбрать. Создайте канал в Telegram и вернитесь сюда.",
                        onDismiss = { dialog = null },
                    )
                } else {
                    val none = PersonalChatOption(0L, "Не показывать")
                    val options = if (account?.personalChatId != 0L) listOf(none) + chats else chats
                    ExpressiveChoiceSheet(
                        icon = Icons.Filled.Campaign,
                        title = "Личный канал",
                        subtitle = "Канал появится в вашем профиле",
                        options = options,
                        selected = options.firstOrNull { it.id == account?.personalChatId },
                        label = { it.title },
                        onSelect = { option ->
                            viewModel.setPersonalChat(option.id)
                            dialog = null
                        },
                        onDismiss = { dialog = null },
                    )
                }
            }
        }
        AccountDialog.AddAccount -> ExpressiveConfirmDialog(
            icon = Icons.Filled.PersonAdd,
            title = "Добавить аккаунт",
            text = "Приложение перезапустится и откроет экран входа. Текущий аккаунт останется в списке, переключаться между аккаунтами можно в настройках.",
            confirmLabel = "Добавить",
            destructive = false,
            onConfirm = {
                dialog = null
                accountManager.addAndRestart()
            },
            onDismiss = { dialog = null },
        )
        AccountDialog.DeleteAvatar -> ExpressiveConfirmDialog(
            icon = Icons.Filled.Delete,
            title = "Удалить аватарку?",
            text = "Текущее фото профиля будет удалено. Предыдущее станет текущим.",
            confirmLabel = "Удалить",
            onConfirm = {
                dialog = null
                viewModel.deleteAvatar()
            },
            onDismiss = { dialog = null },
        )
        AccountDialog.Logout -> ExpressiveConfirmDialog(
            icon = Icons.AutoMirrored.Filled.Logout,
            title = "Выйти из аккаунта?",
            text = "Вы выйдете из аккаунта на этом устройстве. Локальные данные будут удалены.",
            confirmLabel = "Выйти",
            onConfirm = {
                dialog = null
                viewModel.logOut { accountManager.finishLogoutAndRestart() }
            },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }

    if (state.phoneCodeSent) {
        ExpressiveEditDialog(
            icon = Icons.Filled.Sms,
            title = "Код подтверждения",
            labels = listOf("Код из Telegram"),
            initial = listOf(""),
            description = "Введите код, который пришёл на новый номер.",
            confirmLabel = "Подтвердить",
            keyboardType = KeyboardType.Number,
            onConfirm = { values -> viewModel.confirmPhoneChange(values[0]) },
            onDismiss = viewModel::cancelPhoneChange,
        )
    }

    privacyEdit?.let { key ->
        ExpressiveChoiceSheet(
            icon = Icons.Filled.Visibility,
            title = key.title,
            subtitle = "Кто может это видеть",
            options = PrivacyLevel.entries.toList(),
            selected = state.privacy[key],
            label = { it.label },
            onSelect = { level ->
                viewModel.setPrivacy(key, level)
                privacyEdit = null
            },
            onDismiss = { privacyEdit = null },
        )
    }
}

/** Что уже отправлено на сохранение с этого экрана (сбрасывается, когда приходит обновлённый аккаунт). */
private class SentValues {
    var name: Pair<String, String>? = null
    var bio: String? = null
}

private fun openChannels(viewModel: SettingsDetailsViewModel, show: () -> Unit) {
    viewModel.clearPersonalChats()
    viewModel.loadPersonalChats()
    show()
}

private fun BirthdateInfo.format(): String {
    val hasYear = year > 0
    val date = LocalDate.of(if (hasYear) year else 2000, month, day)
    return date.format(
        DateTimeFormatter.ofPattern(if (hasYear) "d MMMM yyyy" else "d MMMM", Locale.forLanguageTag("ru")),
    )
}

@Composable
private fun Chevron() {
    Icon(
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * Поле внутри сегмента группы: скруглённое Expressive-поле с плавающей подписью,
 * необязательным счётчиком оставшихся символов и подсказкой/ошибкой снизу.
 */
@Composable
private fun AccountField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    onFocusLost: () -> Unit,
    singleLine: Boolean = true,
    isError: Boolean = false,
    supporting: String? = null,
    counter: Int? = null,
    imeAction: ImeAction = ImeAction.Done,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        maxLines = if (singleLine) 1 else 4,
        isError = isError,
        shape = RoundedCornerShape(20.dp),
        textStyle = MaterialTheme.typography.titleMedium,
        supportingText = if (supporting != null || counter != null) {
            {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(supporting.orEmpty(), modifier = Modifier.weight(1f))
                    if (counter != null) {
                        Text(
                            counter.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (counter <= 10) scheme.error else scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else null,
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
        keyboardActions = keyboardActions,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .onFocusChanged { if (!it.isFocused) onFocusLost() },
    )
}

/** Строка опасного действия внутри группы: фигурный значок цвета error и красный заголовок. */
@Composable
private fun DangerRow(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = LocalSegmentSource.current,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = 72.dp)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToneBadge(
            polygon = MaterialShapes.SoftBurst,
            icon = icon,
            container = scheme.errorContainer,
            content = scheme.onErrorContainer,
            size = 48.dp,
            iconSize = 24.dp,
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.error, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        }
    }
}

/** Информационный диалог с одной кнопкой «OK»: фигурный значок, крупные углы. */
@Composable
private fun InfoDialog(icon: ImageVector, title: String, text: String, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        icon = {
            ToneBadge(
                polygon = MaterialShapes.Cookie6Sided,
                icon = icon,
                container = scheme.primaryContainer,
                content = scheme.onPrimaryContainer,
                size = 64.dp,
                iconSize = 30.dp,
            )
        },
        title = { Text(title, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
        text = {
            Text(text, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = scheme.onSurfaceVariant)
        },
        confirmButton = { Button(onClick = onDismiss) { Text("OK") } },
    )
}

@Composable
private fun BirthdateDialog(
    initial: BirthdateInfo?,
    onSave: (BirthdateInfo?) -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val initialMillis = remember {
        LocalDate.of(
            initial?.year?.takeIf { it > 0 } ?: 2000,
            initial?.month ?: 1,
            initial?.day ?: 1,
        ).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis,
        yearRange = 1900..LocalDate.now().year,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        confirmButton = {
            Button(onClick = {
                val millis = picker.selectedDateMillis
                if (millis == null) {
                    onDismiss()
                } else {
                    val d = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    onSave(BirthdateInfo(day = d.dayOfMonth, month = d.monthValue, year = d.year))
                }
            }) { Text("Сохранить") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initial != null) {
                    TextButton(
                        onClick = { onSave(null) },
                        colors = ButtonDefaults.textButtonColors(contentColor = scheme.error),
                    ) { Text("Удалить") }
                }
                TextButton(onClick = onDismiss) { Text("Отмена") }
            }
        },
    ) { DatePicker(state = picker) }
}
